package com.example.film_app_mobile.components.room

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal object RoomText {
    val headline = style(22, 28, FontWeight.Bold, -0.2f)
    val heading = style(18, 24, FontWeight.Bold, -0.1f)
    val title = style(16, 22, FontWeight.SemiBold)
    val body = style(14, 20, FontWeight.Normal, 0.1f)
    val description = style(13, 18, FontWeight.Normal, 0.1f)
    val action = style(15, 20, FontWeight.SemiBold, 0.1f)
    val label = style(13, 18, FontWeight.Medium, 0.15f)
    val caption = style(12, 16, FontWeight.Medium, 0.2f)
    val code = style(32, 38, FontWeight.Bold, 5f).copy(fontFamily = FontFamily.Monospace)

    private fun style(size: Int, height: Int, weight: FontWeight, spacing: Float = 0f) = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = size.sp,
        lineHeight = height.sp,
        fontWeight = weight,
        letterSpacing = spacing.sp,
    )
}
