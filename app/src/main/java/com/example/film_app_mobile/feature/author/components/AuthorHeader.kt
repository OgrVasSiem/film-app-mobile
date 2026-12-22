package com.example.film_app_mobile.feature.author.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Pack

@Composable
internal fun AuthorHeader(pack: Pack, pending: Boolean, like: (Pack) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.fillMaxWidth()
                .aspectRatio(1200f / 540f)
                .clip(RoundedCornerShape(18.dp))
                .background(AppTheme.colors.surface)
        ) {
            Poster(pack.coverUrl, Modifier.matchParentSize(), ContentScale.Crop)
            PackHeart(pack, pending, Modifier.align(Alignment.BottomEnd).padding(8.dp), like)
        }
        AppText(pack.title, style = AppTheme.typography.title)
        if (pack.description.isNotBlank()) {
            AppText(pack.description, color = AppTheme.colors.textSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            pack.totalCount?.let {
                AppText(stringResource(R.string.pack_total, it), style = AppTheme.typography.button)
            }
            AppText(
                stringResource(R.string.pack_left, pack.availableCount),
                style = AppTheme.typography.button,
                color = AppTheme.colors.accent,
            )
        }
    }
}
