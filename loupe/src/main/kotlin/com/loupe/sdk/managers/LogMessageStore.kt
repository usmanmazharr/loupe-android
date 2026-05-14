package com.loupe.sdk.managers

import com.loupe.sdk.models.LogMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object LogMessageStore {

    private var capacity = 1_000
    private val buffer = mutableListOf<LogMessage>()
    private val mutex = Mutex()

    private val _messagesFlow = MutableStateFlow<List<LogMessage>>(emptyList())
    val messagesFlow: StateFlow<List<LogMessage>> = _messagesFlow.asStateFlow()

    fun setCapacity(n: Int) { capacity = maxOf(50, n) }

    suspend fun log(
        message: String,
        level: LogMessage.Level = LogMessage.Level.INFO,
        subsystem: String = "",
        category: String = ""
    ) = mutex.withLock {
        val entry = LogMessage(level = level, subsystem = subsystem, category = category, message = message)
        buffer.add(entry)
        if (buffer.size > capacity) {
            buffer.subList(0, buffer.size - capacity).clear()
        }
        _messagesFlow.value = buffer.toList()
    }

    suspend fun clearAll() = mutex.withLock {
        buffer.clear()
        _messagesFlow.value = emptyList()
    }

    fun allMessages(): List<LogMessage> = buffer.toList()
}
