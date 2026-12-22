package com.karta.budget.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.JsonParser
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.remote.KartaSyncApi
import com.karta.budget.data.remote.dto.AuthRequest
import com.karta.budget.data.remote.dto.AuthResponse
import com.karta.budget.domain.worker.CloudSyncWorker
import com.karta.budget.domain.worker.ReminderScheduler
import com.karta.budget.ui.auth.AuthMode
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import retrofit2.HttpException

class RateLimitException(
    val retryAfterSeconds: Int,
    message: String
) : IllegalStateException(message)

/**
 * Coordinates user registration/login, session-token lifecycle, and safe sign-out cleanup.
 */
class AuthRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val api: KartaSyncApi = KartaSyncApi.create {
        runBlocking { preferencesRepository.preferencesFlow.first().sessionToken }
    }
) {
    suspend fun authenticate(
        username: String,
        syncPin: String,
        mode: AuthMode,
        rememberMe: Boolean
    ): Result<AuthResponse> = runCatching {
        val normalizedUsername = username.trim().lowercase()
        val trimmedPin = syncPin.trim()

        require(normalizedUsername.length >= 2) {
            "Username must be at least 2 characters."
        }
        require(trimmedPin.matches(Regex("^\\d{4}$"))) {
            "PIN must be 4 digits."
        }

        val authResponse = try {
            api.registerOrLogin(
                AuthRequest(
                    username = normalizedUsername,
                    syncPin = trimmedPin,
                    mode = mode.apiValue
                )
            )
        } catch (e: HttpException) {
            if (e.code() == 429) {
                val (msg, retryAfter) = parseRateLimitError(e)
                throw RateLimitException(retryAfter, msg)
            }
            throw IllegalStateException(parseHttpError(e) ?: "Authentication failed (${e.code()}).")
        }

        val token = authResponse.sessionToken?.trim().orEmpty()
        require(token.isNotEmpty()) {
            "Server did not return a session token. Please redeploy sync-api to Vercel."
        }

        preferencesRepository.saveAuthSession(
            accountId = authResponse.accountId,
            username = authResponse.username,
            sessionToken = token,
            rememberMe = rememberMe
        )

        CloudSyncWorker.ensurePeriodicSyncSchedule(context)
        ReminderScheduler.ensureDailyReminderSchedule(context)
        cloudSyncRepository.triggerBackgroundPull(isInitialSync = true)

        authResponse
    }

    suspend fun unlockSessionWithBiometrics(): Result<Unit> = runCatching {
        val prefs = preferencesRepository.preferencesFlow.first()
        require(prefs.isSignedIn) { "No active session found." }
        CloudSyncWorker.ensurePeriodicSyncSchedule(context)
        ReminderScheduler.ensureDailyReminderSchedule(context)
        cloudSyncRepository.triggerBackgroundPull()
    }

    suspend fun verifyPin(pin: String): Result<Unit> = runCatching {
        val prefs = preferencesRepository.preferencesFlow.first()
        val username = prefs.username.trim().lowercase()
        val trimmedPin = pin.trim()
        require(username.length >= 2) { "No active account found." }
        require(trimmedPin.matches(Regex("^\\d{4}$"))) { "Enter a 4-digit MPIN." }

        try {
            api.registerOrLogin(
                AuthRequest(
                    username = username,
                    syncPin = trimmedPin,
                    mode = AuthMode.LOGIN.apiValue
                )
            )
        } catch (e: HttpException) {
            if (e.code() == 429) {
                val (msg, retryAfter) = parseRateLimitError(e)
                throw RateLimitException(retryAfter, msg)
            }
            throw IllegalStateException("Invalid MPIN. Please try again.")
        }
    }

    suspend fun signOut() {
        cloudSyncRepository.cancelPendingForegroundPush()
        CloudSyncWorker.cancelAllSyncWork(context)
        ReminderScheduler.cancelAllReminders(context)

        // Best-effort server session revocation; never block sign-out when offline
        runCatching { api.logout() }

        database.withTransaction {
            database.expenseDao().deleteAll()
            database.subscriptionDao().deleteAll()
            database.cashDao().deleteAll()
            database.cardDao().deleteAll()
            database.eWalletDao().deleteAll()
            database.transferDao().deleteAll()
            database.wishlistDao().deleteAll()
            database.splitDao().deleteAll()
        }
        preferencesRepository.clearAuthSession()
    }

    private fun parseHttpError(exception: HttpException): String? = runCatching {
        val rawBody = exception.response()?.errorBody()?.string() ?: return@runCatching null
        val json = JsonParser.parseString(rawBody).asJsonObject
        json.get("error")?.asString?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun parseRateLimitError(exception: HttpException): Pair<String, Int> {
        val headerSeconds = exception.response()?.headers()?.get("Retry-After")?.toIntOrNull()
        val parsed = runCatching {
            val rawBody = exception.response()?.errorBody()?.string() ?: return@runCatching null
            val json = JsonParser.parseString(rawBody).asJsonObject
            val msg = json.get("error")?.asString
            val retry = json.get("retryAfterSeconds")?.asInt
            msg to retry
        }.getOrNull()

        val retrySeconds = (parsed?.second ?: headerSeconds ?: 60).coerceAtLeast(1)
        val message = parsed?.first?.takeIf { it.isNotBlank() }
            ?: "Too many failed attempts. Try again in ${retrySeconds}s."
        return message to retrySeconds
    }
}
