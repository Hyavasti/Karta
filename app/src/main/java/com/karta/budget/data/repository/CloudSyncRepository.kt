package com.karta.budget.data.repository

import androidx.room.withTransaction
import com.google.gson.JsonParser
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.remote.KartaSyncApi
import com.karta.budget.data.remote.dto.AuthRequest
import com.karta.budget.data.remote.dto.CardSyncDto
import com.karta.budget.data.remote.dto.CashEntrySyncDto
import com.karta.budget.data.remote.dto.ExpenseSyncDto
import com.karta.budget.data.remote.dto.SubscriptionSyncDto
import com.karta.budget.data.remote.dto.SyncPullRequest
import com.karta.budget.data.remote.dto.SyncPushRequest
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class CloudSyncResult(
    val syncedAt: Long,
    val message: String
)

/**
 * Coordinates snapshot push/pull between the offline-first Room [AppDatabase]
 * and the Neon PostgreSQL Vercel sync API.
 */
class CloudSyncRepository(
    private val database: AppDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val api: KartaSyncApi = KartaSyncApi.create()
) {
    private val autoSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoPushJob: Job? = null

    fun triggerAutoPush() {
        autoPushJob?.cancel()
        autoPushJob = autoSyncScope.launch {
            delay(600L)
            val prefs = preferencesRepository.preferencesFlow.first()
            if (prefs.isSignedIn && prefs.syncPin.matches(Regex("^\\d{4,6}$"))) {
                backupNow()
            }
        }
    }

    suspend fun backupNow(): Result<CloudSyncResult> = runCatching {
        val prefs = preferencesRepository.preferencesFlow.first()
        validateCredentials(prefs.username, prefs.syncPin)

        val accountId = resolveAccountId(
            existingAccountId = prefs.neonSyncId,
            username = prefs.username.trim(),
            syncPin = prefs.syncPin.trim()
        )

        val cards = database.cardDao().observeAllCards().first()
        val expenses = database.expenseDao().observeFilteredExpenses(0L, null).first()
        val cashEntries = database.cashDao().observeAllEntries().first()
        val subscriptions = database.subscriptionDao().observeAllSubscriptions().first()

        val response = try {
            api.push(
                SyncPushRequest(
                    accountId = accountId,
                    syncPin = prefs.syncPin.trim(),
                    cards = cards.map { it.toDto() },
                    expenses = expenses.map { it.toDto() },
                    cashEntries = cashEntries.map { it.toDto() },
                    subscriptions = subscriptions.map { it.toDto() }
                )
            )
        } catch (e: HttpException) {
            throw IllegalStateException(parseHttpError(e) ?: "Backup failed (HTTP ${e.code()}).")
        }

        preferencesRepository.updateSyncStatus(
            accountId = accountId,
            lastSyncedTimestamp = response.syncedAt
        )

        val totalRecords = response.counts.cards +
            response.counts.expenses +
            response.counts.cashEntries +
            response.counts.subscriptions

        CloudSyncResult(
            syncedAt = response.syncedAt,
            message = "Backed up $totalRecords records"
        )
    }

    suspend fun restoreFromCloud(): Result<CloudSyncResult> = runCatching {
        val prefs = preferencesRepository.preferencesFlow.first()
        validateCredentials(prefs.username, prefs.syncPin)

        val accountId = resolveAccountId(
            existingAccountId = prefs.neonSyncId,
            username = prefs.username.trim(),
            syncPin = prefs.syncPin.trim()
        )

        val pulled = try {
            api.pull(
                SyncPullRequest(
                    accountId = accountId,
                    syncPin = prefs.syncPin.trim()
                )
            )
        } catch (e: HttpException) {
            throw IllegalStateException(parseHttpError(e) ?: "Sync failed (HTTP ${e.code()}).")
        }

        database.withTransaction {
            database.expenseDao().deleteAll()
            database.subscriptionDao().deleteAll()
            database.cashDao().deleteAll()
            database.cardDao().deleteAll()

            pulled.cards.forEach { card ->
                database.cardDao().upsert(card.toEntity())
            }
            pulled.expenses.forEach { expense ->
                database.expenseDao().upsert(expense.toEntity())
            }
            pulled.cashEntries.forEach { entry ->
                database.cashDao().upsert(entry.toEntity())
            }
            pulled.subscriptions.forEach { sub ->
                database.subscriptionDao().upsert(sub.toEntity())
            }
        }

        preferencesRepository.updateSyncStatus(
            accountId = accountId,
            lastSyncedTimestamp = pulled.pulledAt
        )

        val totalRecords = pulled.cards.size +
            pulled.expenses.size +
            pulled.cashEntries.size +
            pulled.subscriptions.size

        CloudSyncResult(
            syncedAt = pulled.pulledAt,
            message = "Restored $totalRecords records"
        )
    }

    private suspend fun resolveAccountId(
        existingAccountId: String,
        username: String,
        syncPin: String
    ): String {
        if (existingAccountId.isNotBlank()) return existingAccountId
        val auth = api.registerOrLogin(
            AuthRequest(
                username = username.trim().lowercase(),
                syncPin = syncPin,
                mode = "login"
            )
        )
        return auth.accountId
    }

    private fun validateCredentials(username: String, syncPin: String) {
        require(username.trim().length >= 2) {
            "Set a Username in Account first."
        }
        require(syncPin.trim().matches(Regex("^\\d{4,6}$"))) {
            "Enter a 4–6 digit Sync PIN."
        }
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
        expirationDate = expirationDate
    )

    private fun ExpenseEntity.toDto() = ExpenseSyncDto(
        id = id,
        title = title,
        amount = amount,
        category = category.name,
        timestamp = timestamp,
        cardId = cardId,
        customCategoryLabel = customCategoryLabel
    )

    private fun CashEntryEntity.toDto() = CashEntrySyncDto(
        id = id,
        amount = amount,
        source = source,
        timestamp = timestamp
    )

    private fun SubscriptionEntity.toDto() = SubscriptionSyncDto(
        id = id,
        serviceName = serviceName,
        amount = amount,
        billingCycle = billingCycle.name,
        nextBillingTimestamp = nextBillingTimestamp,
        reminderDaysBefore = reminderDaysBefore,
        cardId = cardId,
        customIntervalDays = customIntervalDays
    )

    private fun CardSyncDto.toEntity() = CardEntity(
        id = id,
        cardName = cardName,
        lastFourDigits = lastFourDigits,
        spendingLimit = spendingLimit,
        accentHex = accentHex,
        expirationDate = expirationDate
    )

    private fun ExpenseSyncDto.toEntity() = ExpenseEntity(
        id = id,
        title = title,
        amount = amount,
        category = ExpenseCategory.entries.firstOrNull { it.name == category } ?: ExpenseCategory.OTHER,
        timestamp = timestamp,
        cardId = cardId,
        customCategoryLabel = customCategoryLabel
    )

    private fun CashEntrySyncDto.toEntity() = CashEntryEntity(
        id = id,
        amount = amount,
        source = source,
        timestamp = timestamp
    )

    private fun SubscriptionSyncDto.toEntity() = SubscriptionEntity(
        id = id,
        serviceName = serviceName,
        amount = amount,
        billingCycle = BillingCycle.entries.firstOrNull { it.name == billingCycle } ?: BillingCycle.MONTHLY,
        nextBillingTimestamp = nextBillingTimestamp,
        reminderDaysBefore = reminderDaysBefore,
        cardId = cardId,
        customIntervalDays = customIntervalDays
    )
}
