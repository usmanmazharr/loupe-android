package com.loupe.sdk.models

enum class SortOrder(val displayName: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    SLOWEST("Slowest First"),
    FASTEST("Fastest First"),
    LARGEST_RESPONSE("Largest Response");
}

enum class StatusFilter(val displayName: String) {
    ALL("All"),
    SUCCESS("2xx"),
    REDIRECT("3xx"),
    CLIENT_ERROR("4xx"),
    SERVER_ERROR("5xx"),
    FAILED("Failed"),
    PENDING("Pending");

    fun matches(entry: NetworkEntry): Boolean = when (this) {
        ALL          -> true
        SUCCESS      -> entry.statusCode?.let { it in 200..<300 } ?: false
        REDIRECT     -> entry.statusCode?.let { it in 300..<400 } ?: false
        CLIENT_ERROR -> entry.statusCode?.let { it in 400..<500 } ?: false
        SERVER_ERROR -> entry.statusCode?.let { it in 500..<600 } ?: false
        FAILED       -> entry.status == NetworkEntryStatus.FAILED || entry.error != null
        PENDING      -> !entry.status.isTerminal
    }
}

enum class MethodFilter(val displayName: String) {
    ALL("All"), GET("GET"), POST("POST"), PUT("PUT"),
    PATCH("PATCH"), DELETE("DELETE"), HEAD("HEAD"), OPTIONS("OPTIONS");

    fun matches(entry: NetworkEntry): Boolean =
        this == ALL || entry.method == displayName
}

data class RequestFilter(
    var searchText: String = "",
    var statusFilter: StatusFilter = StatusFilter.ALL,
    var methodFilter: MethodFilter = MethodFilter.ALL,
    var hostFilter: String = "",
    var excludedDomains: Set<String> = emptySet(),
    var sortOrder: SortOrder = SortOrder.NEWEST,
    var showOnlyFailed: Boolean = false,
    var showOnlyMocked: Boolean = false,
    var maxDuration: Double = 5.0
) {
    val isActive: Boolean
        get() = searchText.isNotEmpty() || statusFilter != StatusFilter.ALL ||
                methodFilter != MethodFilter.ALL || hostFilter.isNotEmpty() ||
                excludedDomains.isNotEmpty() || showOnlyFailed ||
                showOnlyMocked || maxDuration < 5.0

    fun apply(entries: List<NetworkEntry>): List<NetworkEntry> {
        var result = entries.toMutableList()

        if (searchText.isNotEmpty()) {
            val q = searchText.lowercase()
            result = result.filter {
                it.url.toString().lowercase().contains(q) ||
                it.method.lowercase().contains(q) ||
                it.statusCode?.toString()?.contains(q) == true
            }.toMutableList()
        }

        if (statusFilter != StatusFilter.ALL) result = result.filter { statusFilter.matches(it) }.toMutableList()
        if (methodFilter != MethodFilter.ALL) result = result.filter { methodFilter.matches(it) }.toMutableList()
        if (hostFilter.isNotEmpty()) result = result.filter { it.host.contains(hostFilter) }.toMutableList()
        if (excludedDomains.isNotEmpty()) result = result.filter { it.host !in excludedDomains }.toMutableList()
        if (showOnlyFailed) result = result.filter { it.error != null || it.status == NetworkEntryStatus.FAILED }.toMutableList()
        if (showOnlyMocked) result = result.filter { it.isMocked }.toMutableList()
        if (maxDuration < 5.0) result = result.filter { (it.timing.totalDuration ?: 0.0) <= maxDuration }.toMutableList()

        when (sortOrder) {
            SortOrder.NEWEST          -> result.sortByDescending { it.timing.startDate }
            SortOrder.OLDEST          -> result.sortBy { it.timing.startDate }
            SortOrder.SLOWEST         -> result.sortByDescending { it.timing.totalDuration ?: 0.0 }
            SortOrder.FASTEST         -> result.sortBy { it.timing.totalDuration ?: 0.0 }
            SortOrder.LARGEST_RESPONSE -> result.sortByDescending { it.responseSize }
        }

        return result
    }
}
