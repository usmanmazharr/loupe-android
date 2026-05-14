package com.loupe.sdk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loupe.sdk.models.NetworkEntry
import com.loupe.sdk.ui.components.MethodBadge
import com.loupe.sdk.ui.theme.loupeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(entries: List<NetworkEntry>, onBack: () -> Unit) {
    val colors = loupeColors()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        TopAppBar(
            title = { Text("Insights", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, titleContentColor = colors.ink)
        )

        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(48.dp), tint = colors.mist)
                    Spacer(Modifier.height(12.dp))
                    Text("No requests yet", color = colors.fog)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Stat tiles
                item {
                    val total = entries.size
                    val success = entries.count { it.statusCode?.let { c -> c in 200..<300 } ?: false }
                    val failed = entries.count { it.error != null || (it.statusCode ?: 0) >= 400 }
                    val avgDuration = entries.mapNotNull { it.timing.totalDuration }.average().takeIf { !it.isNaN() }
                    val totalBytes = entries.sumOf { it.responseSize }
                    val durations = entries.mapNotNull { it.timing.totalDuration }.sorted()
                    val p95 = if (durations.isNotEmpty()) durations[(durations.size * 0.95).toInt().coerceAtMost(durations.size - 1)] else null

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatTile("Total", "$total", Icons.Default.GridView, Color(0xFF1B4DFF), Modifier.weight(1f))
                            StatTile("Success", if (total > 0) "${success * 100 / total}%" else "—",
                                Icons.Default.CheckCircle, colors.success, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatTile("Failures", "$failed", Icons.Default.Warning, colors.danger, Modifier.weight(1f),
                                sub = if (total > 0) "${failed * 100 / total}% of total" else null)
                            StatTile("Bandwidth", formatSize(totalBytes), Icons.Default.Download, Color(0xFF5B4DBE), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatTile("Avg", avgDuration?.let { formatDuration(it) } ?: "—", Icons.Default.Timer, colors.warning, Modifier.weight(1f))
                            StatTile("p95", p95?.let { formatDuration(it) } ?: "—", Icons.Default.Speed, Color(0xFF9C27B0), Modifier.weight(1f))
                        }
                    }
                }

                // Slowest 5
                item {
                    val slowest = entries
                        .filter { it.timing.totalDuration != null }
                        .sortedByDescending { it.timing.totalDuration }
                        .take(5)
                    if (slowest.isNotEmpty()) {
                        EntryListSection(title = "Slowest 5", entries = slowest) { entry ->
                            Text(formatDuration(entry.timing.totalDuration ?: 0.0),
                                fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = colors.danger)
                        }
                    }
                }

                // Recent failures
                item {
                    val failures = entries.filter { it.error != null || (it.statusCode ?: 0) >= 400 }.take(5)
                    if (failures.isNotEmpty()) {
                        EntryListSection(title = "Recent Failures", entries = failures) { entry ->
                            Text(entry.statusCode?.toString() ?: "—",
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = colors.danger)
                        }
                    }
                }

                // Top hosts
                item {
                    val byHost = entries.groupBy { it.host }
                        .mapValues { (_, v) -> Triple(v.size, v.sumOf { it.responseSize }, v.mapNotNull { it.timing.totalDuration }) }
                        .entries.sortedByDescending { it.value.first }
                        .take(5)

                    if (byHost.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("TOP HOSTS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.fog, letterSpacing = 0.6.sp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.cardBackground)
                            ) {
                                byHost.forEachIndexed { index, (host, stats) ->
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.fog)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(host.ifEmpty { "—" }, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 1)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("${stats.first} requests", fontSize = 10.sp, color = colors.mist)
                                                Text(formatSize(stats.second), fontSize = 10.sp, color = colors.mist)
                                                val avg = stats.third.average().takeIf { !it.isNaN() }
                                                if (avg != null) Text("avg ${formatDuration(avg)}", fontSize = 10.sp, color = colors.mist)
                                            }
                                        }
                                    }
                                    if (index < byHost.size - 1) HorizontalDivider(modifier = Modifier.padding(start = 36.dp), color = colors.hairline)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, sub: String? = null) {
    val colors = loupeColors()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.cardBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = color)
            Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = colors.fog)
        }
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.ink)
        if (sub != null) Text(sub, fontSize = 10.sp, color = colors.mist)
    }
}

@Composable
private fun EntryListSection(
    title: String,
    entries: List<NetworkEntry>,
    trailing: @Composable (NetworkEntry) -> Unit
) {
    val colors = loupeColors()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.fog, letterSpacing = 0.6.sp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.cardBackground)
        ) {
            entries.forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MethodBadge(method = entry.method)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.path.ifEmpty { "/" }, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 1)
                        Text(entry.host, fontSize = 10.sp, color = colors.mist, maxLines = 1)
                    }
                    trailing(entry)
                }
                if (index < entries.size - 1) HorizontalDivider(modifier = Modifier.padding(start = 12.dp), color = colors.hairline)
            }
        }
    }
}

private fun formatDuration(t: Double): String =
    if (t < 1) "${(t * 1000).toInt()}ms" else String.format("%.2fs", t)

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}
