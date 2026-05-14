package com.loupe.sdk.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loupe.sdk.models.NetworkEntry
import com.loupe.sdk.models.StatusFilter
import com.loupe.sdk.ui.components.MethodBadge
import com.loupe.sdk.ui.components.StatusBadge
import com.loupe.sdk.ui.theme.loupeColors
import com.loupe.sdk.ui.theme.statusColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoupeScreen(
    onDismiss: () -> Unit,
    viewModel: LoupeViewModel = viewModel()
) {
    val colors = loupeColors()
    val allEntries by viewModel.allEntries.collectAsState()
    val filteredEntries by viewModel.filteredEntries.collectAsState()
    val searchText by viewModel.searchText.collectAsState()
    val activeStatusFilter by viewModel.activeStatusFilter.collectAsState()
    val isGrouped by viewModel.isGrouped.collectAsState()

    var showFilters by remember { mutableStateOf(false) }
    var showInsights by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(false) }
    var showAnalytics by remember { mutableStateOf(false) }
    var showCompose by remember { mutableStateOf(false) }
    var selectedEntry by remember { mutableStateOf<NetworkEntry?>(null) }

    when {
        showInsights -> InsightsScreen(entries = allEntries, onBack = { showInsights = false })
        showConsole -> ConsoleScreen(onBack = { showConsole = false })
        showAnalytics -> AnalyticsScreen(onBack = { showAnalytics = false })
        showCompose -> ComposeScreen(onBack = { showCompose = false })
        selectedEntry != null -> RequestDetailScreen(entry = selectedEntry!!, onBack = { selectedEntry = null })
        showFilters -> FilterScreen(
            filter = viewModel.filter.collectAsState().value,
            onFilterChanged = { viewModel.updateFilter(it) },
            onBack = { showFilters = false }
        )
        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                // Top bar
                TopAppBar(
                    title = { Text("Loupe", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        var menuExpanded by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text("Compose Request") },
                                    onClick = { showCompose = true; menuExpanded = false },
                                    leadingIcon = { Icon(Icons.Default.Send, contentDescription = null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Console") },
                                    onClick = { showConsole = true; menuExpanded = false },
                                    leadingIcon = { Icon(Icons.Default.List, contentDescription = null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Events") },
                                    onClick = { showAnalytics = true; menuExpanded = false },
                                    leadingIcon = { Icon(Icons.Default.Timeline, contentDescription = null) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Insights") },
                                    onClick = { showInsights = true; menuExpanded = false },
                                    leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null) }
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.toggleGrouped() }) {
                            Icon(
                                if (isGrouped) Icons.Default.ViewList else Icons.Default.List,
                                contentDescription = "Toggle grouping",
                                tint = if (isGrouped) colors.accent else colors.fog
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        titleContentColor = colors.ink,
                        navigationIconContentColor = colors.ink,
                        actionIconContentColor = colors.ink
                    )
                )

                // Search bar
                SearchBar(
                    searchText = searchText,
                    onSearchTextChanged = { viewModel.setSearchText(it) },
                    onFilterClick = { showFilters = true },
                    filterActive = viewModel.filter.collectAsState().value.isActive
                )

                // Status strip
                StatusStrip(
                    allEntries = allEntries,
                    activeFilter = activeStatusFilter,
                    onFilterSelected = { viewModel.setStatusFilter(it) },
                    viewModel = viewModel
                )

                // Active filter banner
                val filterCount = viewModel.activeFilterCount()
                if (filterCount > 0) {
                    ActiveFilterBanner(count = filterCount, onClear = { viewModel.clearAllFilters() })
                }

                HorizontalDivider(color = colors.hairline)

                // Request list
                if (filteredEntries.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.WifiOff,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = colors.mist
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("No requests yet", color = colors.fog)
                        }
                    }
                } else if (isGrouped) {
                    GroupedRequestList(
                        entries = filteredEntries,
                        viewModel = viewModel,
                        onEntryClick = { selectedEntry = it }
                    )
                } else {
                    FlatRequestList(
                        entries = filteredEntries,
                        onEntryClick = { selectedEntry = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBar(
    searchText: String,
    onSearchTextChanged: (String) -> Unit,
    onFilterClick: () -> Unit,
    filterActive: Boolean
) {
    val colors = loupeColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.mist)
            TextField(
                value = searchText,
                onValueChange = onSearchTextChanged,
                placeholder = { Text("Search URL, method, status…", fontSize = 14.sp, color = colors.mist) },
                modifier = Modifier.weight(1f).heightIn(min = 24.dp),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = colors.accent,
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp)
            )
            if (searchText.isNotEmpty()) {
                IconButton(onClick = { onSearchTextChanged("") }, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Cancel, contentDescription = "Clear", tint = colors.mist, modifier = Modifier.size(16.dp))
                }
            }
        }
        IconButton(
            onClick = onFilterClick,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (filterActive) colors.accent.copy(alpha = 0.12f) else colors.surface)
        ) {
            Icon(
                Icons.Default.Tune,
                contentDescription = "Filters",
                tint = if (filterActive) colors.accent else colors.ink,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StatusStrip(
    allEntries: List<NetworkEntry>,
    activeFilter: StatusFilter,
    onFilterSelected: (StatusFilter) -> Unit,
    viewModel: LoupeViewModel
) {
    val colors = loupeColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatPill("All", allEntries.size, colors.fog, activeFilter == StatusFilter.ALL) {
            onFilterSelected(if (activeFilter == StatusFilter.ALL) StatusFilter.ALL else StatusFilter.ALL)
        }
        val c2 = viewModel.count2xx(allEntries)
        if (c2 > 0) StatPill("2xx", c2, colors.success, activeFilter == StatusFilter.SUCCESS) {
            onFilterSelected(if (activeFilter == StatusFilter.SUCCESS) StatusFilter.ALL else StatusFilter.SUCCESS)
        }
        val c3 = viewModel.count3xx(allEntries)
        if (c3 > 0) StatPill("3xx", c3, colors.warning, activeFilter == StatusFilter.REDIRECT) {
            onFilterSelected(if (activeFilter == StatusFilter.REDIRECT) StatusFilter.ALL else StatusFilter.REDIRECT)
        }
        val c4 = viewModel.count4xx(allEntries)
        if (c4 > 0) StatPill("4xx", c4, colors.danger, activeFilter == StatusFilter.CLIENT_ERROR) {
            onFilterSelected(if (activeFilter == StatusFilter.CLIENT_ERROR) StatusFilter.ALL else StatusFilter.CLIENT_ERROR)
        }
        val c5 = viewModel.count5xx(allEntries)
        if (c5 > 0) StatPill("5xx", c5, colors.critical, activeFilter == StatusFilter.SERVER_ERROR) {
            onFilterSelected(if (activeFilter == StatusFilter.SERVER_ERROR) StatusFilter.ALL else StatusFilter.SERVER_ERROR)
        }
        val cFail = viewModel.countFailed(allEntries)
        if (cFail > 0) StatPill("ERR", cFail, Color.Red, activeFilter == StatusFilter.FAILED) {
            onFilterSelected(if (activeFilter == StatusFilter.FAILED) StatusFilter.ALL else StatusFilter.FAILED)
        }
        val cPend = viewModel.countPending(allEntries)
        if (cPend > 0) StatPill("···", cPend, colors.accent, activeFilter == StatusFilter.PENDING) {
            onFilterSelected(if (activeFilter == StatusFilter.PENDING) StatusFilter.ALL else StatusFilter.PENDING)
        }
    }
}

@Composable
private fun StatPill(label: String, count: Int, color: Color, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) color else color.copy(alpha = 0.10f), label = "pill-bg")
    val fg by animateColorAsState(if (selected) Color.White else color, label = "pill-fg")
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text("$count", color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActiveFilterBanner(count: Int, onClear: () -> Unit) {
    val colors = loupeColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.accent.copy(alpha = 0.07f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$count filter${if (count == 1) "" else "s"} active",
            color = colors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onClear) {
            Text("Clear All", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent)
                    .padding(horizontal = 12.dp, vertical = 5.dp))
        }
    }
}

@Composable
fun RequestRow(entry: NetworkEntry, onClick: () -> Unit) {
    val colors = loupeColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MethodBadge(method = entry.method)
            Text(
                text = entry.path.ifEmpty { "/" },
                color = colors.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            if (entry.isPinned) {
                Icon(Icons.Default.Star, contentDescription = "Pinned",
                    tint = colors.warning, modifier = Modifier.size(14.dp))
            }
            StatusBadge(code = entry.statusCode)
        }
        Spacer(Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(entry.host, color = colors.mist, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text(entry.timing.formattedDuration, color = colors.fog, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun FlatRequestList(entries: List<NetworkEntry>, onEntryClick: (NetworkEntry) -> Unit) {
    val colors = loupeColors()
    LazyColumn {
        items(entries, key = { it.id }) { entry ->
            RequestRow(entry = entry, onClick = { onEntryClick(entry) })
            HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 16.dp))
        }
    }
}

@Composable
private fun GroupedRequestList(
    entries: List<NetworkEntry>,
    viewModel: LoupeViewModel,
    onEntryClick: (NetworkEntry) -> Unit
) {
    val colors = loupeColors()
    val groups = entries
        .groupBy { viewModel.classifyEndpoint(it) }
        .toSortedMap(compareBy { if (it == "Other") "zzz" else it })

    LazyColumn {
        groups.forEach { (category, items) ->
            item(key = "header-$category") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        category.uppercase(),
                        color = colors.fog,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text("${items.size}", color = colors.mist, fontSize = 11.sp)
                }
            }
            items(items, key = { it.id }) { entry ->
                RequestRow(entry = entry, onClick = { onEntryClick(entry) })
                HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 16.dp))
            }
        }
    }
}
