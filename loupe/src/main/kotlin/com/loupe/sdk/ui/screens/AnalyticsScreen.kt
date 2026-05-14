package com.loupe.sdk.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.loupe.sdk.managers.AnalyticsEventStore
import com.loupe.sdk.models.AnalyticsEvent
import com.loupe.sdk.ui.theme.loupeColors
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(onBack: () -> Unit) {
    val colors = loupeColors()
    val events by AnalyticsEventStore.eventsFlow.collectAsState()
    var search by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf<String?>(null) }
    var groupByScreen by remember { mutableStateOf(true) }

    val providers = events.map { it.provider }.distinct().sorted()

    val filtered = events.reversed().filter { e ->
        (selectedProvider == null || e.provider == selectedProvider) &&
        (search.isEmpty() ||
            e.name.contains(search, ignoreCase = true) ||
            e.provider.contains(search, ignoreCase = true) ||
            e.propertiesPreview.contains(search, ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        TopAppBar(
            title = { Text("Events", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
            },
            actions = {
                IconButton(onClick = { groupByScreen = !groupByScreen }) {
                    Icon(
                        if (groupByScreen) Icons.Default.ViewList else Icons.Default.List,
                        contentDescription = "Toggle grouping",
                        tint = if (groupByScreen) colors.accent else colors.fog
                    )
                }
                IconButton(onClick = {
                    kotlinx.coroutines.MainScope().launch { AnalyticsEventStore.clearAll() }
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Clear", tint = colors.fog)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, titleContentColor = colors.ink)
        )

        // Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.mist)
            TextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search events…", fontSize = 14.sp, color = colors.mist) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = colors.accent, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp)
            )
        }

        // Provider pills
        if (providers.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProviderPill("All", selectedProvider == null, colors.fog) { selectedProvider = null }
                providers.forEach { p ->
                    ProviderPill(p, selectedProvider == p, colors.accent) {
                        selectedProvider = if (selectedProvider == p) null else p
                    }
                }
            }
        }

        HorizontalDivider(color = colors.hairline)

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Timeline, contentDescription = null, modifier = Modifier.size(48.dp), tint = colors.mist)
                    Spacer(Modifier.height(12.dp))
                    Text("No events yet", color = colors.fog)
                    Text("Call Loupe.trackEvent(\"…\") to add one.", fontSize = 12.sp, color = colors.mist)
                }
            }
        } else if (groupByScreen) {
            val grouped = filtered.groupBy { it.screen ?: "Unknown" }
                .toSortedMap(compareBy { if (it == "Unknown") "zzz" else it })

            LazyColumn {
                grouped.forEach { (screen, screenEvents) ->
                    item(key = "screen-$screen") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Smartphone, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accent)
                            Text(screen.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.fog, letterSpacing = 0.6.sp)
                            Text("${screenEvents.size}", fontSize = 11.sp, color = colors.mist)
                        }
                    }
                    items(screenEvents, key = { it.id }) { event ->
                        EventRow(event)
                        HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 16.dp))
                    }
                }
            }
        } else {
            LazyColumn {
                items(filtered, key = { it.id }) { event ->
                    EventRow(event)
                    HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun ProviderPill(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) color else color.copy(alpha = 0.10f), label = "pill")
    val fg by animateColorAsState(if (selected) Color.White else color, label = "pill-fg")
    Text(
        text = label,
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
private fun EventRow(event: AnalyticsEvent) {
    val colors = loupeColors()
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    event.provider,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.accentSoft)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
                Text(event.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink)
            }
            if (event.propertiesPreview.isNotEmpty()) {
                Text(event.propertiesPreview, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.fog, maxLines = 2)
            }
        }
        Text(timeFormat.format(event.timestamp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.mist)
    }
}
