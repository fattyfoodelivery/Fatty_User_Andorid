package com.orikino.fatty.data.interceptors

import com.orikino.fatty.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

/**
 * Lets one request wait longer than the client's 60 seconds, for slow development endpoints
 * (e.g. requesting an OTP). Mark the request with `@Headers("X-Read-Timeout-Seconds: 180")`.
 *
 * The header is always removed so it never reaches the server, but it only takes effect in debug
 * builds: release builds keep the normal limit.
 */
class LongTimeoutInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val seconds = chain.request().header(HEADER)?.toIntOrNull()
        val request = chain.request().newBuilder().removeHeader(HEADER).build()
        if (seconds == null || !BuildConfig.DEBUG) return chain.proceed(request)
        return chain.withReadTimeout(seconds, TimeUnit.SECONDS).proceed(request)
    }

    companion object {
        const val HEADER = "X-Read-Timeout-Seconds"
    }
}
