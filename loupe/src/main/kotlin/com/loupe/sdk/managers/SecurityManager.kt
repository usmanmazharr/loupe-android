package com.loupe.sdk.managers

import com.loupe.sdk.core.LoupeConfiguration
import org.json.JSONArray
import org.json.JSONObject

class SecurityManager(private val configuration: LoupeConfiguration) {

    fun sanitizeHeaders(headers: Map<String, String>): Map<String, String> =
        headers.mapValues { (key, value) ->
            if (configuration.sensitiveHeaders.any { it.equals(key, ignoreCase = true) })
                configuration.maskingString
            else value
        }

    fun sanitizeBody(body: ByteArray?): ByteArray? {
        if (body == null || body.isEmpty()) return body
        return try {
            val text = body.toString(Charsets.UTF_8)
            val json = when {
                text.trimStart().startsWith("{") -> {
                    val obj = JSONObject(text)
                    maskJsonObject(obj)
                    obj.toString(2)
                }
                text.trimStart().startsWith("[") -> {
                    val arr = JSONArray(text)
                    maskJsonArray(arr)
                    arr.toString(2)
                }
                else -> return body
            }
            json.toByteArray(Charsets.UTF_8)
        } catch (_: Exception) {
            body
        }
    }

    private fun maskJsonObject(obj: JSONObject) {
        for (key in obj.keys().asSequence().toList()) {
            if (configuration.sensitiveBodyKeys.any { it.equals(key, ignoreCase = true) }) {
                obj.put(key, configuration.maskingString)
            } else {
                when (val value = obj.opt(key)) {
                    is JSONObject -> maskJsonObject(value)
                    is JSONArray -> maskJsonArray(value)
                }
            }
        }
    }

    private fun maskJsonArray(arr: JSONArray) {
        for (i in 0 until arr.length()) {
            when (val value = arr.opt(i)) {
                is JSONObject -> maskJsonObject(value)
                is JSONArray -> maskJsonArray(value)
            }
        }
    }
}
