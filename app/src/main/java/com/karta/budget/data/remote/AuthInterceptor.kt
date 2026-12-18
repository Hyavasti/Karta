package com.karta.budget.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches the active Bearer session token to outgoing Karta sync requests.
 */
class AuthInterceptor(
    private val tokenProvider: () -> String?
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenProvider()?.trim()?.takeIf { it.isNotEmpty() }

        val request = if (token != null && original.header("Authorization") == null) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }

        return chain.proceed(request)
    }
}
