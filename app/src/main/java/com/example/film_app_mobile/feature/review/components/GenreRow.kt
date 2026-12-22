package com.example.film_app_mobile.feature.review.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Pack

@Composable
internal fun GenreRow(
    pack: Pack,
    open: () -> Unit,
    details: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth().then(
                if (pack.locked) Modifier.clickable(role = Role.Button, onClick = open) else Modifier
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(pack.title, Modifier.weight(1f), style = AppTheme.typography.title)
            when {
                pack.locked -> Icon(
                    painterResource(R.drawable.pack_lock),
                    stringResource(R.string.pack_premium_label),
                    Modifier.size(48.dp).padding(12.dp),
                    tint = AppTheme.colors.gold,
                )
                pack.finished -> CompletedBadge(Modifier)
                else -> AppText(
                    stringResource(R.string.pack_see_all),
                    Modifier.clickable(role = Role.Button, onClick = open).padding(vertical = 14.dp),
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.accent,
                )
            }
        }
        if (!pack.locked && !pack.finished && pack.preview.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(pack.preview.take(10), key = { it.id }) { item ->
                    val description = stringResource(R.string.pack_preview_title, item.title, item.year)
                    Poster(
                        item.posterUrl,
                        Modifier
                            .width(108.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppTheme.colors.surface)
                            .semantics { contentDescription = description }
                            .clickable(role = Role.Button) { details(item.id) },
                        ContentScale.Crop,
                    )
                }
            }
        }
    }
}
