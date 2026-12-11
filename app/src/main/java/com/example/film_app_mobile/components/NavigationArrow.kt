package com.example.film_app_mobile.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun NavigationArrow(
    back: Boolean = false,
    description: String? = null,
    tint: Color = AppTheme.colors.accent,
) {
    Icon(
        painterResource(R.drawable.ic_arrow_back),
        description,
        Modifier.size(24.dp).rotate(if (back) 0f else 180f),
        tint,
    )
}
