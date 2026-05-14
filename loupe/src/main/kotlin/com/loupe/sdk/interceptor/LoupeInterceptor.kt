package com.loupe.sdk.interceptor

import com.loupe.sdk.managers.LogManager
import com.loupe.sdk.models.ContentType
import com.loupe.sdk.models.NetworkEntry
import com.loupe.sdk.models.TimingMetrics
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.net.URL
import java.util.Date

class LoupeInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val timing = TimingMetrics(startDate = Date())

        val requestBody = request.body?.let { body ->
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readByteArray()
        }

        val entry = NetworkEntry.from(
            url = URL(request.url.toString()),
            method = request.method,
            headers = request.headers.toMap(),
            body = requestBody
        )

        runBlocking { LogManager.begin(entry) }

        return try {
            val response = chain.proceed(request)
            timing.firstByteDate = Date()

            val responseBody = response.body
            val bodyBytes = responseBody?.bytes() ?: ByteArray(0)
            timing.endDate = Date()

            val responseHeaders = response.headers.toMap()
            val contentType = ContentType.parse(response.header("Content-Type"))
            val maxBody = com.loupe.sdk.Loupe.configuration.maxBodySize
            val bodyToStore = if (maxBody == 0 || bodyBytes.size <= maxBody) bodyBytes
                              else bodyBytes.copyOf(maxBody)

            runBlocking {
                LogManager.complete(
                    id = entry.id,
                    responseHeaders = responseHeaders,
                    responseBody = bodyToStore,
                    statusCode = response.code,
                    responseSize = bodyBytes.size.toLong(),
                    contentType = contentType,
                    timing = timing,
                    isMocked = false
                )
            }

            response.newBuilder()
                .body(bodyBytes.toResponseBody(responseBody?.contentType()))
                .build()
        } catch (e: Exception) {
            timing.endDate = Date()
            runBlocking { LogManager.fail(entry.id, e, timing) }
            throw e
        }
    }
}

private fun okhttp3.Headers.toMap(): Map<String, String> =
    (0 until size).associate { name(it) to value(it) }
