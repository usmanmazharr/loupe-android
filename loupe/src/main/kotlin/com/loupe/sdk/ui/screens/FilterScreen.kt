package com.loupe.sdk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loupe.sdk.models.MethodFilter
import com.loupe.sdk.models.RequestFilter
import com.loupe.sdk.models.SortOrder
import com.loupe.sdk.ui.components.SectionTitle
import com.loupe.sdk.ui.theme.loupeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterScreen(
    filter: RequestFilter,
    onFilterChanged: (RequestFilter) -> Unit,
    onBack: () -> Unit
) {
    val colors = loupeColors()
    var current by remember { mutableStateOf(filter) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        TopAppBar(
            title = { Text("Filters", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = {
                    onFilterChanged(current)
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
            },
            actions = {
                TextButton(onClick = {
                    current = RequestFilter()
                    onFilterChanged(current)
                }) {
                    Text("Reset", color = colors.accent)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, titleContentColor = colors.ink)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Method filter
            SectionTitle("Method")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MethodFilter.entries.forEach { m ->
                    val selected = current.methodFilter == m
                    Text(
                        text = m.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) androidx.compose.ui.graphics.Color.White else colors.ink,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.accent else colors.surface)
                            .clickable { current = current.copy(methodFilter = m) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Sort order
            SectionTitle("Sort By")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SortOrder.entries.forEach { s ->
                    val selected = current.sortOrder == s
                    Text(
                        text = s.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) androidx.compose.ui.graphics.Color.White else colors.ink,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.accent else colors.surface)
                            .clickable { current = current.copy(sortOrder = s) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Toggles
            SectionTitle("Options")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.cardBackground)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show only failed", fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                    Switch(
                        checked = current.showOnlyFailed,
                        onCheckedChange = { current = current.copy(showOnlyFailed = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                    )
                }
                HorizontalDivider(color = colors.hairline)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show only mocked", fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                    Switch(
                        checked = current.showOnlyMocked,
                        onCheckedChange = { current = current.copy(showOnlyMocked = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
                    )
                }
            }

            // Max duration slider
            SectionTitle("Max Duration")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.cardBackground)
                    .padding(16.dp)
            ) {
                Text(
                    if (current.maxDuration >= 5.0) "No limit" else String.format("%.1f s", current.maxDuration),
                    fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink
                )
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = current.maxDuration.toFloat(),
                    onValueChange = { current = current.copy(maxDuration = it.toDouble()) },
                    valueRange = 0.1f..5.0f,
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                )
            }

            // Host filter
            SectionTitle("Host Filter")
            OutlinedTextField(
                value = current.hostFilter,
                onValueChange = { current = current.copy(hostFilter = it) },
                placeholder = { Text("e.g. api.example.com", fontSize = 13.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent, unfocusedBorderColor = colors.hairline,
                    cursorColor = colors.accent, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink
                )
            )

            Spacer(Modifier.height(40.dp))
        }
    }
}
