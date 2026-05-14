package com.loupe.sdk.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import com.loupe.sdk.ui.screens.LoupeScreen
import com.loupe.sdk.ui.theme.LoupeTheme

class LoupeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LoupeTheme {
                LoupeScreen(onDismiss = { finish() })
            }
        }
    }
}
