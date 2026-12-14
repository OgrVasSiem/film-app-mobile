package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun PosterRating(
    rating: Double?,
    modifier: Modifier = Modifier,
    userRating: Double? = null,
) {
    if (rating == null && userRating == null) return
    Row(
        modifier.padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (rating != null) {
            Row(
                Modifier.background(AppTheme.colors.onGold, CircleShape)
                    .border(1.dp, AppTheme.colors.gold.copy(alpha = .3f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    painterResource(R.drawable.material_star),
                    null,
                    Modifier.size(12.dp),
                    tint = AppTheme.colors.gold,
                )
                AppText(
                    stringResource(R.string.rating_value, rating),
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.gold,
                )
            }
        }
        if (userRating != null) {
            AppText(
                stringResource(R.string.user_rating_value, userRating),
                Modifier.background(AppTheme.colors.accent, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                style = AppTheme.typography.button,
                color = AppTheme.colors.onAccent,
            )
        }
    }
}
