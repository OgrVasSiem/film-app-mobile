package com.example.film_app_mobile.utils.extention

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
fun Modifier.panel(): Modifier {
    val shape = RoundedCornerShape(14.dp)
    return background(AppTheme.colors.surface, shape).border(1.dp, AppTheme.colors.border, shape)
}
