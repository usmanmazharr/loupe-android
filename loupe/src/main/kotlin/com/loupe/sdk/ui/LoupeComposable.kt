package com.loupe.sdk.ui

import androidx.compose.runtime.Composable
import com.loupe.sdk.ui.screens.LoupeScreen
import com.loupe.sdk.ui.theme.LoupeTheme

@Composable
fun LoupeView(onDismiss: () -> Unit) {
    LoupeTheme {
        LoupeScreen(onDismiss = onDismiss)
    }
}
