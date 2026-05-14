package com.loupe.sdk.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loupe.sdk.managers.LogManager
import com.loupe.sdk.models.NetworkEntry
import com.loupe.sdk.models.NetworkEntryStatus
import com.loupe.sdk.models.RequestFilter
import com.loupe.sdk.models.StatusFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class LoupeViewModel : ViewModel() {

    private val _filter = MutableStateFlow(RequestFilter())
    val filter: StateFlow<RequestFilter> = _filter.asStateFlow()

    private val _searchText = MutableStateFlow("")
    val searchText: StateFlow<String> = _searchText.asStateFlow()

    private val _activeStatusFilter = MutableStateFlow(StatusFilter.ALL)
    val activeStatusFilter: StateFlow<StatusFilter> = _activeStatusFilter.asStateFlow()

    private val _isGrouped = MutableStateFlow(true)
    val isGrouped: StateFlow<Boolean> = _isGrouped.asStateFlow()

    val allEntries: StateFlow<List<NetworkEntry>> = LogManager.entriesFlow

    val filteredEntries: StateFlow<List<NetworkEntry>> = combine(
        allEntries, _filter, _searchText, _activeStatusFilter
    ) { entries, filter, search, status ->
        val f = filter.copy(searchText = search, statusFilter = status)
        f.apply(entries)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stats
    fun count2xx(entries: List<NetworkEntry>) = entries.count { it.statusCode?.let { c -> c in 200..<300 } ?: false }
    fun count3xx(entries: List<NetworkEntry>) = entries.count { it.statusCode?.let { c -> c in 300..<400 } ?: false }
    fun count4xx(entries: List<NetworkEntry>) = entries.count { it.statusCode?.let { c -> c in 400..<500 } ?: false }
    fun count5xx(entries: List<NetworkEntry>) = entries.count { it.statusCode?.let { c -> c in 500..<600 } ?: false }
    fun countFailed(entries: List<NetworkEntry>) = entries.count { it.status == NetworkEntryStatus.FAILED }
    fun countPending(entries: List<NetworkEntry>) = entries.count { !it.status.isTerminal }

    fun activeFilterCount(): Int {
        var n = 0
        if (_searchText.value.isNotEmpty()) n++
        if (_activeStatusFilter.value != StatusFilter.ALL) n++
        if (_filter.value.methodFilter != com.loupe.sdk.models.MethodFilter.ALL) n++
        if (_filter.value.excludedDomains.isNotEmpty()) n++
        if (_filter.value.showOnlyFailed) n++
        if (_filter.value.showOnlyMocked) n++
        if (_filter.value.maxDuration < 5.0) n++
        return n
    }

    fun setSearchText(text: String) { _searchText.value = text }
    fun setStatusFilter(filter: StatusFilter) { _activeStatusFilter.value = filter }
    fun toggleGrouped() { _isGrouped.value = !_isGrouped.value }
    fun updateFilter(filter: RequestFilter) { _filter.value = filter }

    fun clearAllFilters() {
        _filter.value = RequestFilter()
        _searchText.value = ""
        _activeStatusFilter.value = StatusFilter.ALL
    }

    fun classifyEndpoint(entry: NetworkEntry): String {
        val genericSegments = setOf(
            "api", "v1", "v2", "v3", "v4", "v5",
            "rest", "graphql", "gql", "rpc",
            "service", "services", "data", "public", "private",
            "mobile", "app", "apps", "web"
        )
        val segments = entry.url.path
            .split("/")
            .filter { it.isNotEmpty() }

        for (seg in segments) {
            val lower = seg.lowercase()
            if (lower in genericSegments) continue
            if (lower.startsWith("v") && lower.drop(1).all { it.isDigit() }) continue
            if (seg.all { it.isDigit() }) continue
            if (seg.length == 36 && seg.count { it == '-' } == 4) continue
            return seg.replaceFirstChar { it.uppercase() }
        }
        return "Other"
    }
}
