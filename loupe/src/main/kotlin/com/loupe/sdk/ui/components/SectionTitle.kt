package com.loupe.sdk.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextTransform
import androidx.compose.ui.unit.sp
import com.loupe.sdk.ui.theme.loupeColors

@Composable
fun SectionTitle(text: String) {
    val colors = loupeColors()
    Text(
        text = text.uppercase(),
        color = colors.fog,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp
    )
}
