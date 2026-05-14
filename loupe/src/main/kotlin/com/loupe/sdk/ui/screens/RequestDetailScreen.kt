package com.loupe.sdk.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loupe.sdk.formatters.CURLGenerator
import com.loupe.sdk.formatters.JSONFormatter
import com.loupe.sdk.formatters.JSONNode
import com.loupe.sdk.models.NetworkEntry
import com.loupe.sdk.ui.components.MethodBadge
import com.loupe.sdk.ui.components.SectionTitle
import com.loupe.sdk.ui.components.StatusBadge
import com.loupe.sdk.ui.theme.loupeColors
import com.loupe.sdk.ui.theme.statusColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestDetailScreen(entry: NetworkEntry, onBack: () -> Unit) {
    val colors = loupeColors()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MethodBadge(method = entry.method)
                    Text(entry.path.ifEmpty { "/" }, fontSize = 14.sp, maxLines = 1,
                        fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
            },
            actions = {
                IconButton(onClick = {
                    val curl = CURLGenerator.generate(entry)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("cURL", curl))
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy cURL", tint = colors.fog)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colors.background,
                titleContentColor = colors.ink,
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Overview
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.cardBackground)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(code = entry.statusCode)
                        Text(entry.timing.formattedDuration, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = colors.fog)
                        if (entry.isMocked) {
                            Text("MOCKED", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.warning,
                                modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(colors.warning.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Text(entry.url.toString(), fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = colors.ink)
                    if (entry.responseSize > 0) {
                        Text("Response: ${formatBytes(entry.responseSize)}", fontSize = 11.sp, color = colors.fog)
                    }
                    entry.error?.let { err ->
                        Text("Error: ${err.localizedDescription}", fontSize = 11.sp, color = colors.danger)
                    }
                }
            }

            // Request headers
            if (entry.requestHeaders.isNotEmpty()) {
                item {
                    HeadersSection(title = "Request Headers", headers = entry.requestHeaders)
                }
            }

            // Request body
            entry.requestBody?.let { body ->
                if (body.isNotEmpty()) {
                    item {
                        BodySection(title = "Request Body", body = body)
                    }
                }
            }

            // Response headers
            if (entry.responseHeaders.isNotEmpty()) {
                item {
                    HeadersSection(title = "Response Headers", headers = entry.responseHeaders)
                }
            }

            // Response body
            entry.responseBody?.let { body ->
                if (body.isNotEmpty()) {
                    item {
                        BodySection(title = "Response Body (${formatBytes(body.size.toLong())})", body = body)
                    }
                }
            }

            // Query parameters
            if (entry.queryParameters.isNotEmpty()) {
                item {
                    HeadersSection(title = "Query Parameters", headers = entry.queryParameters)
                }
            }
        }
    }
}

@Composable
private fun HeadersSection(title: String, headers: Map<String, String>) {
    val colors = loupeColors()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(text = title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(colors.cardBackground)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for ((key, value) in headers.toSortedMap()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(key, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace,
                        color = colors.fog, modifier = Modifier.width(120.dp))
                    Text(value, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.ink,
                        modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BodySection(title: String, body: ByteArray) {
    val colors = loupeColors()
    val text = body.toString(Charsets.UTF_8)
    val jsonNode = remember(body) { JSONFormatter.parse(body) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(text = title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(colors.cardBackground)
                .padding(10.dp)
        ) {
            if (jsonNode != null) {
                JSONTreeComposable(node = jsonNode, depth = 0)
            } else {
                Text(text, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.ink)
            }
        }
    }
}

@Composable
private fun JSONTreeComposable(node: JSONNode, depth: Int) {
    val colors = loupeColors()
    when (node) {
        is JSONNode.ObjectNode, is JSONNode.ArrayNode -> {
            val children = when (node) {
                is JSONNode.ObjectNode -> node.children
                is JSONNode.ArrayNode -> node.children
                else -> emptyList()
            }
            var expanded by remember { mutableStateOf(depth < 2) }
            Row(
                modifier = Modifier
                    .clickable { expanded = !expanded }
                    .padding(start = (depth * 12).dp, top = 2.dp, bottom = 2.dp)
            ) {
                Text(if (expanded) "▼ " else "▶ ", fontSize = 10.sp, color = colors.fog)
                if (node.key != null) {
                    Text("${node.key}: ", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonKey, fontWeight = FontWeight.Medium)
                }
                Text(node.typeLabel, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.fog)
            }
            if (expanded) {
                for (child in children) {
                    JSONTreeComposable(node = child, depth = depth + 1)
                }
            }
        }
        is JSONNode.StringNode -> {
            Row(Modifier.padding(start = (depth * 12).dp, top = 1.dp, bottom = 1.dp)) {
                if (node.key != null) {
                    Text("${node.key}: ", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonKey, fontWeight = FontWeight.Medium)
                }
                Text("\"${node.value}\"", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonString)
            }
        }
        is JSONNode.NumberNode -> {
            Row(Modifier.padding(start = (depth * 12).dp, top = 1.dp, bottom = 1.dp)) {
                if (node.key != null) {
                    Text("${node.key}: ", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonKey, fontWeight = FontWeight.Medium)
                }
                Text(node.typeLabel, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonNumber)
            }
        }
        is JSONNode.BoolNode -> {
            Row(Modifier.padding(start = (depth * 12).dp, top = 1.dp, bottom = 1.dp)) {
                if (node.key != null) {
                    Text("${node.key}: ", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonKey, fontWeight = FontWeight.Medium)
                }
                Text(node.typeLabel, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonBool)
            }
        }
        is JSONNode.NullNode -> {
            Row(Modifier.padding(start = (depth * 12).dp, top = 1.dp, bottom = 1.dp)) {
                if (node.key != null) {
                    Text("${node.key}: ", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonKey, fontWeight = FontWeight.Medium)
                }
                Text("null", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.jsonNull)
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}
