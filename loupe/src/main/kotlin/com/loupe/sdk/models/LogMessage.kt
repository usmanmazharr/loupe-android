package com.loupe.sdk.models

import java.util.Date
import java.util.UUID

data class LogMessage(
    val id: UUID = UUID.randomUUID(),
    val timestamp: Date = Date(),
    val level: Level,
    val subsystem: String = "",
    val category: String = "",
    val message: String
) {
    enum class Level(val displayName: String, val rank: Int) {
        TRACE("Trace", 0),
        DEBUG("Debug", 1),
        INFO("Info", 2),
        NOTICE("Notice", 3),
        WARNING("Warning", 4),
        ERROR("Error", 5),
        FAULT("Fault", 6);
    }
}
