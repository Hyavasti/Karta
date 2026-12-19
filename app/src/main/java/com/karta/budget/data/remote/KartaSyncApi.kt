package com.karta.budget.data.remote

import com.karta.budget.data.remote.dto.AuthRequest
import com.karta.budget.data.remote.dto.AuthResponse
import com.karta.budget.data.remote.dto.LogoutResponse
import com.karta.budget.data.remote.dto.SyncPullRequest
import com.karta.budget.data.remote.dto.SyncPullResponse
import com.karta.budget.data.remote.dto.SyncPushRequest
import com.karta.budget.data.remote.dto.SyncPushResponse
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface KartaSyncApi {

    @POST("api/auth/register-or-login")
    suspend fun registerOrLogin(@Body request: AuthRequest): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout(): LogoutResponse

    @POST("api/sync/push")
    suspend fun push(@Body request: SyncPushRequest): SyncPushResponse

    @POST("api/sync/pull")
    suspend fun pull(@Body request: SyncPullRequest): SyncPullResponse

    companion object {
        const val BASE_URL = "https://karta-seven-sigma.vercel.app/"

        fun create(tokenProvider: () -> String? = { null }): KartaSyncApi {
            val client = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor(tokenProvider))
                .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
                .retryOnConnectionFailure(true)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(KartaSyncApi::class.java)
        }
    }
}
