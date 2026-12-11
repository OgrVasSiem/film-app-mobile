package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun ProfileCard(
    premium: Boolean = false,
    verticalPadding: Int = 0,
    borderColor: androidx.compose.ui.graphics.Color? = null,
    borderBrush: androidx.compose.ui.graphics.Brush? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .background(AppTheme.colors.surface, shape)
                .then(
                    when {
                        borderBrush != null -> Modifier.border(2.dp, borderBrush, shape)
                        premium ->
                            Modifier.border(1.dp, AppTheme.colors.gold.copy(alpha = .4f), shape)
                        borderColor != null -> Modifier.border(1.dp, borderColor, shape)
                        else -> Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = verticalPadding.dp),
        verticalArrangement = Arrangement.Top,
        content = content,
    )
}
