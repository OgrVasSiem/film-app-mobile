package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun ProfileRow(
    icon: Int,
    title: String,
    subtitle: String? = null,
    highlighted: Boolean = false,
    tint: androidx.compose.ui.graphics.Color? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painterResource(icon),
            null,
            Modifier.size(if (subtitle == null) 22.dp else 40.dp)
                .then(
                    if (subtitle == null) Modifier
                    else
                        Modifier.background(
                                when {
                                    tint != null -> tint.copy(alpha = .16f)
                                    highlighted -> AppTheme.colors.goldSurface
                                    else -> AppTheme.colors.sheet
                                },
                                androidx.compose.foundation.shape.CircleShape,
                            )
                            .padding(10.dp)
                ),
            tint =
                tint
                    ?: if (highlighted || icon == com.example.film_app_mobile.R.drawable.ic_fire_streak)
                        AppTheme.colors.gold
                    else AppTheme.colors.accent,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            AppText(
                title,
                style = AppTheme.typography.button,
                color = if (highlighted) AppTheme.colors.gold else AppTheme.colors.textPrimary,
            )
            subtitle?.let {
                AppText(
                    it,
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textPrimary.copy(alpha = .76f),
                )
            }
        }
        trailing()
    }
}
