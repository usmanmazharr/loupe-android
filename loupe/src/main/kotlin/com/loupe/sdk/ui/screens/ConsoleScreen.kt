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
import com.loupe.sdk.managers.LogMessageStore
import com.loupe.sdk.models.LogMessage
import com.loupe.sdk.ui.theme.loupeColors
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleScreen(onBack: () -> Unit) {
    val colors = loupeColors()
    val messages by LogMessageStore.messagesFlow.collectAsState()
    var search by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf<LogMessage.Level?>(null) }

    val filtered = messages.reversed().filter { m ->
        (levelFilter == null || m.level == levelFilter) &&
        (search.isEmpty() ||
            m.message.contains(search, ignoreCase = true) ||
            m.subsystem.contains(search, ignoreCase = true) ||
            m.category.contains(search, ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        TopAppBar(
            title = { Text("Console", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
            },
            actions = {
                IconButton(onClick = {
                    kotlinx.coroutines.MainScope().launch { LogMessageStore.clearAll() }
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
                placeholder = { Text("Search messages…", fontSize = 14.sp, color = colors.mist) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = colors.accent, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp)
            )
            if (search.isNotEmpty()) {
                IconButton(onClick = { search = "" }, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Cancel, contentDescription = "Clear", tint = colors.mist, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Level pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LevelPill(label = "All", color = colors.fog, selected = levelFilter == null) {
                levelFilter = if (levelFilter == null) null else null
            }
            LogMessage.Level.entries.forEach { level ->
                LevelPill(
                    label = level.displayName,
                    color = levelColor(level),
                    selected = levelFilter == level
                ) {
                    levelFilter = if (levelFilter == level) null else level
                }
            }
        }

        HorizontalDivider(color = colors.hairline)

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(40.dp), tint = colors.mist)
                    Spacer(Modifier.height(8.dp))
                    Text("No log messages", color = colors.fog)
                    Text("Call Loupe.log(\"…\") to add one.", fontSize = 12.sp, color = colors.mist)
                }
            }
        } else {
            LazyColumn {
                items(filtered, key = { it.id }) { msg ->
                    ConsoleRow(msg)
                }
            }
        }
    }
}

@Composable
private fun LevelPill(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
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
private fun ConsoleRow(msg: LogMessage) {
    val colors = loupeColors()
    val color = levelColor(msg.level)
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.cardBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = msg.level.displayName.uppercase(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(color)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
                if (msg.subsystem.isNotEmpty()) {
                    Text(msg.subsystem, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.fog, maxLines = 1)
                }
                if (msg.category.isNotEmpty()) {
                    Text("· ${msg.category}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.mist, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                Text(timeFormat.format(msg.timestamp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.mist)
            }
            Text(msg.message, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = colors.ink)
        }
    }
}

private fun levelColor(level: LogMessage.Level): Color = when (level) {
    LogMessage.Level.TRACE, LogMessage.Level.DEBUG -> Color.Gray
    LogMessage.Level.INFO, LogMessage.Level.NOTICE -> Color(0xFF1B4DFF)
    LogMessage.Level.WARNING -> Color(0xFFFF9800)
    LogMessage.Level.ERROR -> Color.Red
    LogMessage.Level.FAULT -> Color(0xFF9C27B0)
}
