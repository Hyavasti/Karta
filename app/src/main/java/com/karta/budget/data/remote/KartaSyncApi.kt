package com.karta.budget.data.remote

import com.karta.budget.data.remote.dto.AuthRequest
import com.karta.budget.data.remote.dto.AuthResponse
import com.karta.budget.data.remote.dto.SyncPullRequest
import com.karta.budget.data.remote.dto.SyncPullResponse
import com.karta.budget.data.remote.dto.SyncPushRequest
import com.karta.budget.data.remote.dto.SyncPushResponse
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface KartaSyncApi {

    @POST("api/auth/register-or-login")
    suspend fun registerOrLogin(@Body request: AuthRequest): AuthResponse

    @POST("api/sync/push")
    suspend fun push(@Body request: SyncPushRequest): SyncPushResponse

    @POST("api/sync/pull")
    suspend fun pull(@Body request: SyncPullRequest): SyncPullResponse

    companion object {
        fun create(baseUrl: String): KartaSyncApi {
            val normalizedUrl = baseUrl.trim().let { url ->
                if (url.endsWith("/")) url else "$url/"
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(KartaSyncApi::class.java)
        }
    }
}
