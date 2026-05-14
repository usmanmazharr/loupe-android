package com.loupe.sdk.managers

import android.util.Log
import com.loupe.sdk.core.LoupeConfiguration
import com.loupe.sdk.models.ContentType
import com.loupe.sdk.models.NetworkEntry
import com.loupe.sdk.models.NetworkEntryStatus
import com.loupe.sdk.models.NetworkError
import com.loupe.sdk.models.TimingMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

object LogManager {

    private const val TAG = "Loupe"

    private var configuration = LoupeConfiguration()
    private var securityManager = SecurityManager(LoupeConfiguration())
    private val entries = mutableListOf<NetworkEntry>()
    private val mutex = Mutex()

    private val _entriesFlow = MutableStateFlow<List<NetworkEntry>>(emptyList())
    val entriesFlow: StateFlow<List<NetworkEntry>> = _entriesFlow.asStateFlow()

    fun configure(config: LoupeConfiguration) {
        configuration = config
        securityManager = SecurityManager(config)
        trimToCapacity()
        refreshFlow()
    }

    suspend fun begin(entry: NetworkEntry) = mutex.withLock {
        if (!configuration.isEnabled || !shouldCapture(entry)) return@withLock
        entry.requestHeaders = securityManager.sanitizeHeaders(entry.requestHeaders)
        entry.requestBody = securityManager.sanitizeBody(entry.requestBody)
        entry.status = NetworkEntryStatus.IN_PROGRESS
        entries.add(entry)
        trimToCapacity()
        refreshFlow()
        Log.d(TAG, "→ ${entry.method} ${entry.url}")
    }

    suspend fun complete(
        id: UUID,
        responseHeaders: Map<String, String>,
        responseBody: ByteArray?,
        statusCode: Int,
        responseSize: Long,
        contentType: ContentType,
        timing: TimingMetrics,
        isMocked: Boolean
    ) = mutex.withLock {
        val entry = entries.find { it.id == id } ?: return@withLock
        entry.responseHeaders = securityManager.sanitizeHeaders(responseHeaders)
        entry.responseBody = securityManager.sanitizeBody(responseBody)
        entry.statusCode = statusCode
        entry.responseSize = responseSize
        entry.responseContentType = contentType
        entry.timing = timing
        entry.status = NetworkEntryStatus.COMPLETED
        entry.downloadProgress = 1.0
        entry.isMocked = isMocked
        refreshFlow()
        Log.d(TAG, "← $statusCode ${entry.url} ${timing.formattedDuration}")
    }

    suspend fun fail(id: UUID, error: Throwable, timing: TimingMetrics) = mutex.withLock {
        val entry = entries.find { it.id == id } ?: return@withLock
        entry.error = NetworkError.from(error)
        entry.status = NetworkEntryStatus.FAILED
        entry.timing = timing
        refreshFlow()
        Log.e(TAG, "✕ ${entry.url} – ${error.localizedMessage}")
    }

    suspend fun clearAll(keepPinned: Boolean = true) = mutex.withLock {
        if (keepPinned) entries.removeAll { !it.isPinned } else entries.clear()
        refreshFlow()
    }

    suspend fun setPinned(pinned: Boolean, id: UUID) = mutex.withLock {
        entries.find { it.id == id }?.isPinned = pinned
        refreshFlow()
    }

    suspend fun remove(ids: Set<UUID>) = mutex.withLock {
        entries.removeAll { it.id in ids }
        refreshFlow()
    }

    fun allEntries(): List<NetworkEntry> =
        entries.filter { shouldCapture(it) }.toList()

    fun allDomains(): List<String> =
        entries.map { it.host }.distinct().sorted()

    private fun shouldCapture(entry: NetworkEntry): Boolean {
        if (configuration.allowedHosts.isNotEmpty() && entry.host !in configuration.allowedHosts) return false
        if (entry.host in configuration.ignoredHosts) return false
        for (comp in configuration.ignoredPathComponents) {
            if (comp in entry.path) return false
        }
        return true
    }

    private fun trimToCapacity() {
        while (entries.size > configuration.maxLogCount) {
            val idx = entries.indexOfFirst { !it.isPinned }
            if (idx >= 0) entries.removeAt(idx) else break
        }
    }

    private fun refreshFlow() {
        _entriesFlow.value = entries.filter { shouldCapture(it) }.toList()
    }
}
