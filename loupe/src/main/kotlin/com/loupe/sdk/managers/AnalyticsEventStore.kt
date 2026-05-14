package com.loupe.sdk.managers

import com.loupe.sdk.models.AnalyticsEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object AnalyticsEventStore {

    private var capacity = 2_000
    private val buffer = mutableListOf<AnalyticsEvent>()
    private val mutex = Mutex()
    private var currentScreen: String? = null

    private val _eventsFlow = MutableStateFlow<List<AnalyticsEvent>>(emptyList())
    val eventsFlow: StateFlow<List<AnalyticsEvent>> = _eventsFlow.asStateFlow()

    fun setCapacity(n: Int) { capacity = maxOf(50, n) }

    fun setCurrentScreen(name: String?) {
        currentScreen = if (name.isNullOrEmpty()) null else name
    }

    suspend fun track(
        name: String,
        provider: String = "Custom",
        properties: Map<String, String> = emptyMap(),
        screen: String? = null
    ) = mutex.withLock {
        val event = AnalyticsEvent(
            provider = provider,
            name = name,
            properties = properties,
            screen = screen ?: currentScreen
        )
        buffer.add(event)
        if (buffer.size > capacity) {
            buffer.subList(0, buffer.size - capacity).clear()
        }
        _eventsFlow.value = buffer.toList()
    }

    suspend fun clearAll() = mutex.withLock {
        buffer.clear()
        _eventsFlow.value = emptyList()
    }

    fun allEvents(): List<AnalyticsEvent> = buffer.toList()
}
