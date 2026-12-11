package com.example.film_app_mobile.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun ContentSlot(modifier: Modifier) {
    val phase =
        rememberInfiniteTransition()
            .animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)))
    val base = AppTheme.colors.surface
    val shine = AppTheme.colors.textSecondary.copy(alpha = .22f)
    Spacer(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).drawBehind {
            val span = (size.width + size.height).coerceAtLeast(1f)
            val x = span * (phase.value * 1.6f - .6f)
            drawRect(
                Brush.linearGradient(
                    listOf(base, shine, base),
                    Offset(x, 0f),
                    Offset(x + span * .4f, span * .2f),
                )
            )
        }
    )
}
