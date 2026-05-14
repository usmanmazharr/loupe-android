package com.loupe.sdk.models

import java.net.URL
import java.util.Date
import java.util.UUID

enum class NetworkEntryStatus {
    PENDING, IN_PROGRESS, COMPLETED, FAILED, CANCELLED;

    val isTerminal: Boolean
        get() = this == COMPLETED || this == FAILED || this == CANCELLED
}

enum class ContentType(val displayName: String) {
    JSON("JSON"),
    XML("XML"),
    HTML("HTML"),
    PLAIN_TEXT("Text"),
    IMAGE_JPEG("Image (jpeg)"),
    IMAGE_PNG("Image (png)"),
    IMAGE_GIF("Image (gif)"),
    PDF("PDF"),
    MULTIPART("Multipart"),
    GRAPHQL("GraphQL"),
    BINARY("Binary"),
    UNKNOWN("");

    companion object {
        fun parse(mimeType: String?): ContentType {
            val mime = mimeType?.lowercase() ?: return UNKNOWN
            return when {
                "json" in mime       -> JSON
                "graphql" in mime    -> GRAPHQL
                "xml" in mime        -> XML
                "html" in mime       -> HTML
                "multipart" in mime  -> MULTIPART
                "pdf" in mime        -> PDF
                "image/jpeg" in mime || "image/jpg" in mime -> IMAGE_JPEG
                "image/png" in mime  -> IMAGE_PNG
                "image/gif" in mime  -> IMAGE_GIF
                "text/" in mime      -> PLAIN_TEXT
                "octet-stream" in mime -> BINARY
                else                 -> UNKNOWN
            }
        }
    }
}

data class NetworkError(
    val domain: String,
    val code: Int,
    val localizedDescription: String
) {
    companion object {
        fun from(throwable: Throwable): NetworkError = NetworkError(
            domain = throwable.javaClass.simpleName,
            code = -1,
            localizedDescription = throwable.localizedMessage ?: throwable.message ?: "Unknown error"
        )
    }
}

data class TimingMetrics(
    val startDate: Date = Date(),
    var connectDate: Date? = null,
    var firstByteDate: Date? = null,
    var endDate: Date? = null
) {
    val totalDuration: Double?
        get() = endDate?.let { (it.time - startDate.time) / 1000.0 }

    val timeToFirstByte: Double?
        get() = firstByteDate?.let { (it.time - startDate.time) / 1000.0 }

    val downloadDuration: Double?
        get() {
            val end = endDate ?: return null
            val fb = firstByteDate ?: return null
            return (end.time - fb.time) / 1000.0
        }

    val formattedDuration: String
        get() {
            val d = totalDuration ?: return "—"
            return if (d < 1) "${(d * 1000).toInt()} ms" else String.format("%.2f s", d)
        }
}

class NetworkEntry(
    val id: UUID = UUID.randomUUID(),
    val sessionId: String = UUID.randomUUID().toString(),
    val url: URL,
    val method: String,
    var requestHeaders: Map<String, String> = emptyMap(),
    var requestBody: ByteArray? = null,
    var requestContentType: ContentType = ContentType.UNKNOWN,
    val queryParameters: Map<String, String> = emptyMap(),
    var responseHeaders: Map<String, String> = emptyMap(),
    var responseBody: ByteArray? = null,
    var responseContentType: ContentType = ContentType.UNKNOWN,
    var statusCode: Int? = null,
    var responseSize: Long = 0,
    var status: NetworkEntryStatus = NetworkEntryStatus.PENDING,
    var timing: TimingMetrics = TimingMetrics(),
    var error: NetworkError? = null,
    var retryCount: Int = 0,
    var uploadProgress: Double = 0.0,
    var downloadProgress: Double = 0.0,
    var isMocked: Boolean = false,
    var isPinned: Boolean = false
) {
    val host: String get() = url.host ?: ""
    val path: String get() = url.path ?: ""
    val isSuccess: Boolean get() = statusCode?.let { it in 200..<300 } ?: false

    companion object {
        fun from(
            url: URL,
            method: String,
            headers: Map<String, String> = emptyMap(),
            body: ByteArray? = null
        ): NetworkEntry {
            val queryParams = url.query?.split("&")?.associate { param ->
                val parts = param.split("=", limit = 2)
                parts[0] to (parts.getOrNull(1) ?: "")
            } ?: emptyMap()

            return NetworkEntry(
                url = url,
                method = method.uppercase(),
                requestHeaders = headers,
                requestBody = body,
                requestContentType = ContentType.parse(headers["Content-Type"]),
                queryParameters = queryParams
            )
        }
    }
}
