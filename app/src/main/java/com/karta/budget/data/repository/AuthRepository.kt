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
        mode: AuthMode
    ): Result<AuthResponse> = runCatching {
        val normalizedUsername = username.trim().lowercase()
        val trimmedPin = syncPin.trim()

        require(normalizedUsername.length >= 2) {
            "Username must be at least 2 characters."
        }
        require(trimmedPin.matches(Regex("^\\d{4,6}$"))) {
            "PIN must be 4 to 6 digits."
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
            throw IllegalStateException(parseHttpError(e) ?: "Authentication failed (${e.code()}).")
        }

        val token = authResponse.sessionToken?.trim().orEmpty()
        require(token.isNotEmpty()) {
            "Server did not return a session token. Please redeploy sync-api to Vercel."
        }

        preferencesRepository.saveAuthSession(
            accountId = authResponse.accountId,
            username = authResponse.username,
            sessionToken = token
        )

        val pullResult = cloudSyncRepository.restoreFromCloud()
        if (pullResult.isFailure) {
            preferencesRepository.clearAuthSession()
            throw pullResult.exceptionOrNull()
                ?: IllegalStateException("Signed in, but failed to sync your data.")
        }

        CloudSyncWorker.ensurePeriodicSyncSchedule(context)
        ReminderScheduler.ensureDailyReminderSchedule(context)

        authResponse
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
        }
        preferencesRepository.clearAuthSession()
    }

    private fun parseHttpError(exception: HttpException): String? = runCatching {
        val rawBody = exception.response()?.errorBody()?.string() ?: return@runCatching null
        val json = JsonParser.parseString(rawBody).asJsonObject
        json.get("error")?.asString?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
