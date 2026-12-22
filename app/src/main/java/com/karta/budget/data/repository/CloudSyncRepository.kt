package com.karta.budget.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.JsonParser
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.EWalletEntity
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.data.remote.KartaSyncApi
import com.karta.budget.data.remote.dto.CardSyncDto
import com.karta.budget.data.remote.dto.CashEntrySyncDto
import com.karta.budget.data.remote.dto.EWalletSyncDto
import com.karta.budget.data.remote.dto.ExpenseSyncDto
import com.karta.budget.data.remote.dto.SplitSyncDto
import com.karta.budget.data.remote.dto.SubscriptionSyncDto
import com.karta.budget.data.remote.dto.SyncPullRequest
import com.karta.budget.data.remote.dto.SyncPushRequest
import com.karta.budget.data.remote.dto.TransferSyncDto
import com.karta.budget.data.remote.dto.WishlistSyncDto
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.worker.CloudSyncWorker
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import retrofit2.HttpException

data class CloudSyncResult(
    val syncedAt: Long,
    val message: String
)

/**
 * Coordinates snapshot push/pull between the offline-first Room [AppDatabase]
 * and the authenticated Karta sync API using Last-Write-Wins (LWW) and soft-delete tombstones.
 */
class CloudSyncRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val api: KartaSyncApi = KartaSyncApi.create {
        runBlocking { preferencesRepository.preferencesFlow.first().sessionToken }
    }
) {
    private val autoSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoPushJob: Job? = null
    private var backgroundPullJob: Job? = null

    private val _isBackgroundPulling = MutableStateFlow(false)
    val isBackgroundPulling: StateFlow<Boolean> = _isBackgroundPulling.asStateFlow()

    private val _isInitialSyncInProgress = MutableStateFlow(false)
    val isInitialSyncInProgress: StateFlow<Boolean> = _isInitialSyncInProgress.asStateFlow()

    fun triggerBackgroundPull(isInitialSync: Boolean = false) {
        if (backgroundPullJob?.isActive == true) {
            if (isInitialSync) _isInitialSyncInProgress.value = true
            return
        }
        if (isInitialSync) {
            _isInitialSyncInProgress.value = true
        }
        backgroundPullJob = autoSyncScope.launch {
            _isBackgroundPulling.value = true
            try {
                restoreFromCloud()
            } finally {
                _isBackgroundPulling.value = false
                _isInitialSyncInProgress.value = false
            }
        }
    }

    fun triggerAutoPush() {
        autoPushJob?.cancel()
        autoPushJob = autoSyncScope.launch {
            runCatching {
                preferencesRepository.markPendingSync()
                CloudSyncWorker.enqueueOneTimeSync(context)
            }
            delay(600L)
            val prefs = runCatching { preferencesRepository.preferencesFlow.first() }.getOrNull()
            if (prefs?.isSignedIn == true) {
                backupNow()
            }
        }
    }

    fun cancelPendingForegroundPush() {
        autoPushJob?.cancel()
        autoPushJob = null
        backgroundPullJob?.cancel()
        backgroundPullJob = null
        _isBackgroundPulling.value = false
        _isInitialSyncInProgress.value = false
    }

    suspend fun backupNow(): Result<CloudSyncResult> = runCatching {
        val prefs = preferencesRepository.preferencesFlow.first()
        require(prefs.isSignedIn) {
            "Sign in to back up your data."
        }

        val cards = database.cardDao().getAllForSync()
        val eWallets = database.eWalletDao().getAllForSync()
        val expenses = database.expenseDao().getAllForSync()
        val cashEntries = database.cashDao().getAllForSync()
        val subscriptions = database.subscriptionDao().getAllForSync()
        val transfers = database.transferDao().getAllForSync()
        val wishlist = database.wishlistDao().getAllForSync()
        val splits = database.splitDao().getAllForSync()

        val response = try {
            api.push(
                SyncPushRequest(
                    cards = cards.map { it.toDto() },
                    eWallets = eWallets.map { it.toDto() },
                    expenses = expenses.map { it.toDto() },
                    cashEntries = cashEntries.map { it.toDto() },
                    subscriptions = subscriptions.map { it.toDto() },
                    transfers = transfers.map { it.toDto() },
                    wishlist = wishlist.map { it.toDto() },
                    splits = splits.map { it.toDto() }
                )
            )
        } catch (e: HttpException) {
            if (e.code() == 401) {
                preferencesRepository.clearAuthSession()
                throw IllegalStateException("Session expired. Please sign in again.")
            }
            throw IllegalStateException(parseHttpError(e) ?: "Backup failed (HTTP ${e.code()}).")
        }

        preferencesRepository.markPushSucceeded(response.syncedAt)

        val totalRecords = response.counts.cards +
            response.counts.eWallets +
            response.counts.expenses +
            response.counts.cashEntries +
            response.counts.subscriptions +
            response.counts.transfers +
            response.counts.wishlist +
            response.counts.splits

        CloudSyncResult(
            syncedAt = response.syncedAt,
            message = "Backed up $totalRecords records"
        )
    }

    suspend fun restoreFromCloud(): Result<CloudSyncResult> = runCatching {
        val prefs = preferencesRepository.preferencesFlow.first()
        require(prefs.isSignedIn) {
            "Sign in to restore your data."
        }

        val pulled = try {
            api.pull(SyncPullRequest(lastPulledAt = prefs.lastPulledAt))
        } catch (e: HttpException) {
            if (e.code() == 401) {
                preferencesRepository.clearAuthSession()
                throw IllegalStateException("Session expired. Please sign in again.")
            }
            throw IllegalStateException(parseHttpError(e) ?: "Sync failed (HTTP ${e.code()}).")
        }

        database.withTransaction {
            pulled.cards.forEach { dto ->
                val local = database.cardDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.cardDao().upsert(dto.toEntity())
                }
            }
            pulled.eWallets.orEmpty().forEach { dto ->
                val local = database.eWalletDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.eWalletDao().upsert(dto.toEntity())
                }
            }
            pulled.expenses.forEach { dto ->
                val local = database.expenseDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.expenseDao().upsert(dto.toEntity())
                }
            }
            pulled.cashEntries.forEach { dto ->
                val local = database.cashDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.cashDao().upsert(dto.toEntity())
                }
            }
            pulled.subscriptions.forEach { dto ->
                val local = database.subscriptionDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.subscriptionDao().upsert(dto.toEntity())
                }
            }
            pulled.transfers.orEmpty().forEach { dto ->
                val local = database.transferDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.transferDao().upsert(dto.toEntity())
                }
            }
            pulled.wishlist.orEmpty().forEach { dto ->
                val local = database.wishlistDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.wishlistDao().upsert(dto.toEntity())
                }
            }
            pulled.splits.orEmpty().forEach { dto ->
                val local = database.splitDao().getById(dto.id)
                if (local == null || dto.updatedAt >= local.updatedAt) {
                    database.splitDao().upsert(dto.toEntity())
                }
            }
        }

        preferencesRepository.markPullSucceeded(pulled.pulledAt)

        val totalRecords = pulled.cards.size +
            pulled.eWallets.orEmpty().size +
            pulled.expenses.size +
            pulled.cashEntries.size +
            pulled.subscriptions.size +
            pulled.transfers.orEmpty().size +
            pulled.wishlist.orEmpty().size +
            pulled.splits.orEmpty().size

        CloudSyncResult(
            syncedAt = pulled.pulledAt,
            message = "Restored $totalRecords records"
        )
    }

    private fun parseHttpError(exception: HttpException): String? = runCatching {
        val rawBody = exception.response()?.errorBody()?.string() ?: return@runCatching null
        val json = JsonParser.parseString(rawBody).asJsonObject
        json.get("error")?.asString?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun CardEntity.toDto() = CardSyncDto(
        id = id,
        cardName = cardName,
        lastFourDigits = lastFourDigits,
        spendingLimit = spendingLimit,
        accentHex = accentHex,
        expirationDate = expirationDate,
        cardType = cardType,
        cutOffDay = cutOffDay,
        dueDay = dueDay,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        customColorStartHex = customColorStartHex,
        customColorEndHex = customColorEndHex,
        useCustomColor = useCustomColor
    )

    private fun EWalletEntity.toDto() = EWalletSyncDto(
        id = id,
        provider = provider,
        label = label,
        balance = balance,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        customColorStartHex = customColorStartHex,
        customColorEndHex = customColorEndHex,
        useCustomColor = useCustomColor
    )

    private fun ExpenseEntity.toDto() = ExpenseSyncDto(
        id = id,
        title = title,
        amount = amount,
        category = category.name,
        timestamp = timestamp,
        cardId = cardId,
        eWalletId = eWalletId,
        customCategoryLabel = customCategoryLabel,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun CashEntryEntity.toDto() = CashEntrySyncDto(
        id = id,
        amount = amount,
        source = source,
        timestamp = timestamp,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun SubscriptionEntity.toDto() = SubscriptionSyncDto(
        id = id,
        serviceName = serviceName,
        amount = amount,
        billingCycle = billingCycle.name,
        nextBillingTimestamp = nextBillingTimestamp,
        reminderDaysBefore = reminderDaysBefore,
        cardId = cardId,
        eWalletId = eWalletId,
        customIntervalDays = customIntervalDays,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun CardSyncDto.toEntity() = CardEntity(
        id = id,
        cardName = cardName,
        lastFourDigits = lastFourDigits,
        spendingLimit = spendingLimit,
        accentHex = accentHex,
        expirationDate = expirationDate,
        cardType = if (cardType == CardEntity.TYPE_DEBIT) CardEntity.TYPE_DEBIT else CardEntity.TYPE_CREDIT,
        cutOffDay = cutOffDay,
        dueDay = dueDay,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        customColorStartHex = customColorStartHex,
        customColorEndHex = customColorEndHex,
        useCustomColor = useCustomColor
    )

    private fun EWalletSyncDto.toEntity() = EWalletEntity(
        id = id,
        provider = provider,
        label = label,
        balance = balance,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        customColorStartHex = customColorStartHex,
        customColorEndHex = customColorEndHex,
        useCustomColor = useCustomColor
    )

    private fun ExpenseSyncDto.toEntity() = ExpenseEntity(
        id = id,
        title = title,
        amount = amount,
        category = ExpenseCategory.entries.firstOrNull { it.name == category } ?: ExpenseCategory.OTHER,
        timestamp = timestamp,
        cardId = cardId,
        eWalletId = eWalletId,
        customCategoryLabel = customCategoryLabel,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun CashEntrySyncDto.toEntity() = CashEntryEntity(
        id = id,
        amount = amount,
        source = source,
        timestamp = timestamp,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun SubscriptionSyncDto.toEntity() = SubscriptionEntity(
        id = id,
        serviceName = serviceName,
        amount = amount,
        billingCycle = BillingCycle.entries.firstOrNull { it.name == billingCycle } ?: BillingCycle.MONTHLY,
        nextBillingTimestamp = nextBillingTimestamp,
        reminderDaysBefore = reminderDaysBefore,
        cardId = cardId,
        eWalletId = eWalletId,
        customIntervalDays = customIntervalDays,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun TransferEntity.toDto() = TransferSyncDto(
        id = id,
        fromType = fromType,
        fromId = fromId,
        toType = toType,
        toId = toId,
        amount = amount,
        feeAmount = feeAmount,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun WishlistEntity.toDto() = WishlistSyncDto(
        id = id,
        itemName = itemName,
        price = price,
        category = category,
        status = status,
        unlockAt = unlockAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun SplitEntity.toDto() = SplitSyncDto(
        id = id,
        expenseId = expenseId,
        personName = personName,
        owedAmount = owedAmount,
        isPaid = isPaid,
        paidToType = paidToType,
        paidToId = paidToId,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun TransferSyncDto.toEntity() = TransferEntity(
        id = id,
        fromType = fromType,
        fromId = fromId,
        toType = toType,
        toId = toId,
        amount = amount,
        feeAmount = feeAmount,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun WishlistSyncDto.toEntity() = WishlistEntity(
        id = id,
        itemName = itemName,
        price = price,
        category = category,
        status = status,
        unlockAt = unlockAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )

    private fun SplitSyncDto.toEntity() = SplitEntity(
        id = id,
        expenseId = expenseId,
        personName = personName,
        owedAmount = owedAmount,
        isPaid = isPaid,
        paidToType = paidToType,
        paidToId = paidToId,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted
    )
}
