package com.loupe.sdk.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loupe.sdk.formatters.CURLParser
import com.loupe.sdk.ui.components.SectionTitle
import com.loupe.sdk.ui.theme.loupeColors
import com.loupe.sdk.ui.theme.methodColor
import com.loupe.sdk.ui.theme.statusColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private data class ComposeHeader(val key: String = "", val value: String = "")

private data class ComposeResponse(
    val statusCode: Int,
    val headers: Map<String, String>,
    val body: ByteArray,
    val duration: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeScreen(onBack: () -> Unit) {
    val colors = loupeColors()
    val context = LocalContext.current

    var url by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("GET") }
    var headers by remember { mutableStateOf(listOf(ComposeHeader("Content-Type", "application/json"))) }
    var bodyText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var response by remember { mutableStateOf<ComposeResponse?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showCurlDialog by remember { mutableStateOf(false) }
    var curlInput by remember { mutableStateOf("") }

    val methods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")
    val canSend = url.trim().let { it.startsWith("http://") || it.startsWith("https://") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        TopAppBar(
            title = { Text("Compose", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.ink)
                }
            },
            actions = {
                IconButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    curlInput = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                    showCurlDialog = true
                }) {
                    Icon(Icons.Default.Terminal, contentDescription = "Paste cURL", tint = colors.ink)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, titleContentColor = colors.ink)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // URL + Method
            SectionTitle("Endpoint")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                var expanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { expanded = true },
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(methodColor(method, colors).copy(alpha = 0.12f))
                    ) {
                        Text(method, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold,
                            color = methodColor(method, colors), fontSize = 12.sp, letterSpacing = 0.4.sp)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.fog, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        methods.forEach { m ->
                            DropdownMenuItem(text = { Text(m) }, onClick = { method = m; expanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    placeholder = { Text("https://api.example.com/users", fontSize = 12.sp) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        cursorColor = colors.accent,
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink
                    )
                )
            }

            // Headers
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Headers")
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { headers = headers + ComposeHeader() }) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text("Add", color = colors.accent, fontSize = 12.sp)
                }
            }
            headers.forEachIndexed { index, h ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = h.key,
                        onValueChange = { headers = headers.toMutableList().also { list -> list[index] = h.copy(key = it) } },
                        placeholder = { Text("Key", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.accent, unfocusedBorderColor = colors.hairline,
                            cursorColor = colors.accent, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink)
                    )
                    OutlinedTextField(
                        value = h.value,
                        onValueChange = { headers = headers.toMutableList().also { list -> list[index] = h.copy(value = it) } },
                        placeholder = { Text("Value", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.accent, unfocusedBorderColor = colors.hairline,
                            cursorColor = colors.accent, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink)
                    )
                    IconButton(onClick = { headers = headers.toMutableList().also { it.removeAt(index) } }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.RemoveCircle, contentDescription = "Remove", tint = colors.fog, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Body
            SectionTitle("Body")
            OutlinedTextField(
                value = bodyText,
                onValueChange = { bodyText = it },
                placeholder = { Text("{ \"key\": \"value\" }", fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent, unfocusedBorderColor = colors.hairline,
                    cursorColor = colors.accent, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink
                )
            )

            // Send button
            Button(
                onClick = {
                    isSending = true
                    response = null
                    errorText = null
                    val reqUrl = url.trim()
                    val reqMethod = method
                    val reqHeaders = headers.filter { it.key.isNotEmpty() }
                    val reqBody = bodyText

                    kotlinx.coroutines.MainScope().launch {
                        try {
                            val result = withContext(Dispatchers.IO) {
                                sendRequest(reqUrl, reqMethod, reqHeaders, reqBody)
                            }
                            response = result
                        } catch (e: Exception) {
                            errorText = e.localizedMessage ?: "Unknown error"
                        } finally {
                            isSending = false
                        }
                    }
                },
                enabled = canSend && !isSending,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canSend) colors.accent else colors.fog,
                    disabledContainerColor = colors.fog
                )
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Sending…", color = Color.White, fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            // Error
            errorText?.let { err ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.danger.copy(alpha = 0.10f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                    Text(err, fontSize = 12.sp, color = colors.ink)
                }
            }

            // Response
            response?.let { r ->
                SectionTitle("Response")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${r.statusCode}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp, color = statusColor(r.statusCode, colors),
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(statusColor(r.statusCode, colors).copy(alpha = 0.10f)).padding(horizontal = 8.dp, vertical = 3.dp))
                    Text("${r.duration} ms", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = colors.fog)
                }

                if (r.headers.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.cardBackground).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("HEADERS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.fog)
                        for ((k, v) in r.headers.toSortedMap()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(k, fontSize = 10.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace,
                                    color = colors.fog, modifier = Modifier.width(120.dp))
                                Text(v, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.ink,
                                    modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (r.body.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.cardBackground).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("BODY · ${r.body.size} bytes", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.fog)
                        Text(r.body.toString(Charsets.UTF_8), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.ink)
                    }
                }
            }
        }
    }

    // cURL paste dialog
    if (showCurlDialog) {
        AlertDialog(
            onDismissRequest = { showCurlDialog = false },
            title = { Text("Paste cURL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Loupe will parse the URL, method, headers, and body from the curl command.",
                        fontSize = 12.sp, color = colors.fog)
                    OutlinedTextField(
                        value = curlInput,
                        onValueChange = { curlInput = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent, unfocusedBorderColor = colors.hairline,
                            cursorColor = colors.accent, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = CURLParser.parse(curlInput)
                        if (parsed != null) {
                            url = parsed.url
                            method = parsed.method
                            bodyText = parsed.body
                            headers = if (parsed.headers.isEmpty())
                                listOf(ComposeHeader("Content-Type", "application/json"))
                            else parsed.headers.map { ComposeHeader(it.first, it.second) }
                            errorText = null
                            response = null
                            showCurlDialog = false
                        } else {
                            errorText = "Couldn't parse that as a curl command."
                        }
                    },
                    enabled = curlInput.trim().isNotEmpty()
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showCurlDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun sendRequest(
    url: String, method: String,
    headers: List<ComposeHeader>, body: String
): ComposeResponse {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.requestMethod = method
    connection.connectTimeout = 30_000
    connection.readTimeout = 30_000

    for (h in headers) {
        if (h.key.isNotEmpty()) connection.setRequestProperty(h.key, h.value)
    }

    if (body.isNotEmpty() && method != "GET" && method != "HEAD") {
        connection.doOutput = true
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
    }

    val start = System.currentTimeMillis()
    val statusCode = connection.responseCode
    val responseBody = try {
        connection.inputStream.readBytes()
    } catch (_: Exception) {
        connection.errorStream?.readBytes() ?: ByteArray(0)
    }
    val duration = System.currentTimeMillis() - start

    val responseHeaders = mutableMapOf<String, String>()
    var i = 0
    while (true) {
        val key = connection.getHeaderFieldKey(i) ?: if (i == 0) { i++; continue } else break
        val value = connection.getHeaderField(i) ?: break
        responseHeaders[key] = value
        i++
    }

    connection.disconnect()
    return ComposeResponse(statusCode = statusCode, headers = responseHeaders, body = responseBody, duration = duration)
}
