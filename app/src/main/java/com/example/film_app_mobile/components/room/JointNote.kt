package com.example.film_app_mobile.components.room

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun JointNote(text: String, color: Color = AppTheme.colors.textSecondary) {
    AppText(
        text, Modifier.fillMaxWidth(),
        style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
        color = color, textAlign = TextAlign.Center,
    )
}
