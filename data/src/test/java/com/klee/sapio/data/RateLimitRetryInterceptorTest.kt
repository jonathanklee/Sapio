package com.klee.sapio.data

import com.klee.sapio.data.api.RateLimitRetryInterceptor
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class RateLimitRetryInterceptorTest {

    private val request = Request.Builder().url("https://example.com/api").build()
    private val sleeps = mutableListOf<Long>()

    @Test
    fun `a successful response is returned without retrying`() {
        val chain = chainAnswering(200)

        val response = interceptor().intercept(chain)

        assertEquals(200, response.code)
        assertEquals(emptyList<Long>(), sleeps)
    }

    @Test
    fun `a rate limited request is retried until it succeeds`() {
        val chain = chainAnswering(429, 429, 200)

        val response = interceptor().intercept(chain)

        assertEquals(200, response.code)
        assertEquals(listOf(1_000L, 2_000L), sleeps)
    }

    @Test
    fun `the retry after header sets the delay`() {
        val chain = chainAnswering(429, 200, retryAfter = "2")

        interceptor().intercept(chain)

        assertEquals(listOf(2_000L), sleeps)
    }

    @Test
    fun `retries stop after the maximum number of attempts`() {
        val chain = chainAnswering(429, 429, 429)

        val response = interceptor(maxRetries = 2).intercept(chain)

        assertEquals(429, response.code)
        assertEquals(2, sleeps.size)
    }

    private fun interceptor(maxRetries: Int = 3) =
        RateLimitRetryInterceptor(maxRetries) { sleeps.add(it) }

    private fun chainAnswering(vararg codes: Int, retryAfter: String? = null): Interceptor.Chain {
        val chain = mock(Interceptor.Chain::class.java)
        val responses = codes.map { response(it, retryAfter) }
        `when`(chain.request()).thenReturn(request)
        `when`(chain.proceed(request)).thenReturn(responses.first(), *responses.drop(1).toTypedArray())
        return chain
    }

    private fun response(code: Int, retryAfter: String?): Response {
        val builder = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("")
            .body("".toResponseBody())
        if (retryAfter != null) {
            builder.header("Retry-After", retryAfter)
        }

        return builder.build()
    }
}
