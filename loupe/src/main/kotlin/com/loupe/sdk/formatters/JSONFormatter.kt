package com.loupe.sdk.formatters

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed class JSONNode(val id: UUID = UUID.randomUUID(), val key: String?) {
    class ObjectNode(key: String?, val children: List<JSONNode>) : JSONNode(key = key)
    class ArrayNode(key: String?, val children: List<JSONNode>) : JSONNode(key = key)
    class StringNode(key: String?, val value: String) : JSONNode(key = key)
    class NumberNode(key: String?, val value: Double) : JSONNode(key = key)
    class BoolNode(key: String?, val value: Boolean) : JSONNode(key = key)
    class NullNode(key: String?) : JSONNode(key = key)

    val typeLabel: String
        get() = when (this) {
            is ObjectNode -> "{${children.size}}"
            is ArrayNode -> "[${children.size}]"
            is StringNode -> "\"$value\""
            is NumberNode -> if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
            is BoolNode -> value.toString()
            is NullNode -> "null"
        }

    val isLeaf: Boolean
        get() = this !is ObjectNode && this !is ArrayNode
}

object JSONFormatter {

    fun parse(data: ByteArray): JSONNode? = try {
        val text = data.toString(Charsets.UTF_8).trim()
        when {
            text.startsWith("{") -> nodeFrom(JSONObject(text), null)
            text.startsWith("[") -> nodeFrom(JSONArray(text), null)
            else -> null
        }
    } catch (_: Exception) {
        null
    }

    fun parse(text: String): JSONNode? = parse(text.toByteArray(Charsets.UTF_8))

    private fun nodeFrom(value: Any?, key: String?): JSONNode = when (value) {
        is JSONObject -> {
            val children = value.keys().asSequence().sorted().map { k ->
                nodeFrom(value.opt(k), k)
            }.toList()
            JSONNode.ObjectNode(key, children)
        }
        is JSONArray -> {
            val children = (0 until value.length()).map { i ->
                nodeFrom(value.opt(i), "[$i]")
            }
            JSONNode.ArrayNode(key, children)
        }
        is String -> JSONNode.StringNode(key, value)
        is Number -> JSONNode.NumberNode(key, value.toDouble())
        is Boolean -> JSONNode.BoolNode(key, value)
        else -> JSONNode.NullNode(key)
    }
}
