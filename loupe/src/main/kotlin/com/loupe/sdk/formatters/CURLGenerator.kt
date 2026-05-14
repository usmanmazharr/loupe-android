package com.loupe.sdk.formatters

import com.loupe.sdk.models.NetworkEntry
import java.util.Base64

object CURLGenerator {

    fun generate(entry: NetworkEntry): String {
        val parts = mutableListOf("curl")

        if (entry.method != "GET") {
            parts += listOf("-X", entry.method)
        }

        for ((key, value) in entry.requestHeaders.toSortedMap()) {
            parts += listOf("-H", "\"$key: $value\"")
        }

        entry.requestBody?.let { body ->
            if (body.isNotEmpty()) {
                val text = body.toString(Charsets.UTF_8)
                if (text.isNotEmpty()) {
                    val escaped = text.replace("'", "'\\''")
                    parts += listOf("--data-raw", "'$escaped'")
                } else {
                    val b64 = Base64.getEncoder().encodeToString(body)
                    parts += listOf("--data-binary", "@<(echo $b64 | base64 --decode)")
                }
            }
        }

        parts += "\"${entry.url}\""
        return parts.joinToString(" \\\n  ")
    }
}
