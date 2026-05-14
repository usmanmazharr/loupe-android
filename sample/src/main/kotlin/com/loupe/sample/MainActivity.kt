package com.loupe.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.loupe.sdk.Loupe
import com.loupe.sdk.interceptor.LoupeInterceptor
import com.loupe.sdk.ui.LoupeView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

class MainActivity : ComponentActivity() {

    private val client = OkHttpClient.Builder()
        .addInterceptor(LoupeInterceptor())
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var showLoupe by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val context = LocalContext.current

            if (showLoupe) {
                LoupeView(onDismiss = { showLoupe = false })
            } else {
                MaterialTheme {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Loupe Sample", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(24.dp))

                        Button(onClick = {
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    client.newCall(
                                        Request.Builder()
                                            .url("https://jsonplaceholder.typicode.com/posts")
                                            .build()
                                    ).execute().close()
                                }
                            }
                        }) {
                            Text("GET /posts")
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(onClick = {
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    client.newCall(
                                        Request.Builder()
                                            .url("https://jsonplaceholder.typicode.com/users/1")
                                            .build()
                                    ).execute().close()
                                }
                            }
                        }) {
                            Text("GET /users/1")
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(onClick = {
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    client.newCall(
                                        Request.Builder()
                                            .url("https://jsonplaceholder.typicode.com/posts")
                                            .post(okhttp3.RequestBody.create(
                                                okhttp3.MediaType.parse("application/json"),
                                                """{"title":"foo","body":"bar","userId":1}"""
                                            ))
                                            .build()
                                    ).execute().close()
                                }
                            }
                        }) {
                            Text("POST /posts")
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(onClick = {
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    client.newCall(
                                        Request.Builder()
                                            .url("https://httpstat.us/500")
                                            .build()
                                    ).execute().close()
                                }
                            }
                        }) {
                            Text("GET /500 (error)")
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(onClick = {
                            Loupe.log("Button tapped at ${System.currentTimeMillis()}")
                            Loupe.trackEvent("ButtonTapped", provider = "Custom", properties = mapOf("screen" to "Main"))
                        }) {
                            Text("Log + Track Event")
                        }

                        Spacer(Modifier.height(24.dp))

                        FilledTonalButton(onClick = { showLoupe = true }) {
                            Text("Open Loupe")
                        }
                    }
                }
            }
        }
    }
}
