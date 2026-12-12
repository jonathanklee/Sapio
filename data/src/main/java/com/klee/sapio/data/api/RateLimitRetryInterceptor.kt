package com.klee.sapio.data.api

import okhttp3.Interceptor
import okhttp3.Response

class RateLimitRetryInterceptor(
    private val maxRetries: Int = DEFAULT_MAX_RETRIES,
    private val sleep: (Long) -> Unit = { Thread.sleep(it) }
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        var attempt = 1
        while (isRateLimited(response) && attempt <= maxRetries) {
            val delayMs = retryDelayMs(response, attempt)
            response.close()
            sleep(delayMs)
            response = chain.proceed(chain.request())
            attempt++
        }

        return response
    }

    private fun isRateLimited(response: Response): Boolean {
        return response.code == HTTP_TOO_MANY_REQUESTS
    }

    private fun retryDelayMs(response: Response, attempt: Int): Long {
        val retryAfterSeconds = response.header(RETRY_AFTER_HEADER)?.toLongOrNull()
        if (retryAfterSeconds != null) {
            return minOf(retryAfterSeconds * MILLIS_PER_SECOND, MAX_DELAY_MS)
        }

        return minOf(BASE_DELAY_MS * attempt, MAX_DELAY_MS)
    }

    private companion object {
        const val DEFAULT_MAX_RETRIES = 3
        const val HTTP_TOO_MANY_REQUESTS = 429
        const val RETRY_AFTER_HEADER = "Retry-After"
        const val MILLIS_PER_SECOND = 1_000L
        const val BASE_DELAY_MS = 1_000L
        const val MAX_DELAY_MS = 5_000L
    }
}
