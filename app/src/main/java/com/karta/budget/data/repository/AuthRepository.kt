package com.karta.budget.data.repository

import androidx.room.withTransaction
import com.google.gson.JsonParser
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.remote.KartaSyncApi
import com.karta.budget.data.remote.dto.AuthRequest
import com.karta.budget.data.remote.dto.AuthResponse
import com.karta.budget.ui.auth.AuthMode
import com.karta.budget.ui.settings.UserPreferencesRepository
import retrofit2.HttpException

/**
 * Coordinates user registration/login with Neon and hydrates local Room data on sign-in.
 */
class AuthRepository(
    private val database: AppDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val api: KartaSyncApi = KartaSyncApi.create()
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

        preferencesRepository.saveAuthSession(
            accountId = authResponse.accountId,
            username = authResponse.username,
            syncPin = trimmedPin
        )

        val pullResult = cloudSyncRepository.restoreFromCloud()
        if (pullResult.isFailure) {
            preferencesRepository.clearAuthSession()
            throw pullResult.exceptionOrNull()
                ?: IllegalStateException("Signed in, but failed to sync your cloud data.")
        }

        authResponse
    }

    suspend fun signOut() {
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
