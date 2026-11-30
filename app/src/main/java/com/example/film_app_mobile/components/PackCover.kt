package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun PackCover(
    coverUrl: String?,
    modifier: Modifier,
    blurred: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppTheme.colors.border),
        contentAlignment = Alignment.Center,
    ) {
        if (coverUrl.isNullOrBlank()) {
            AppText(
                text = stringResource(R.string.cover_missing),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
            )
        } else {
            Poster(
                url = coverUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (blurred) Modifier.blur(12.dp)
                        else Modifier
                    ),
                scale = ContentScale.Crop,
            )
        }
    }
}