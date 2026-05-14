package com.loupe.sdk.models

import java.util.Date
import java.util.UUID

data class AnalyticsEvent(
    val id: UUID = UUID.randomUUID(),
    val timestamp: Date = Date(),
    val provider: String,
    val name: String,
    val properties: Map<String, String> = emptyMap(),
    val screen: String? = null
) {
    val propertiesPreview: String
        get() = properties.entries
            .sortedBy { it.key }
            .take(4)
            .joinToString(" · ") { "${it.key}=${it.value}" }
}
