package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Pack

@Composable
internal fun PackHeart(
    pack: Pack,
    pending: Boolean,
    modifier: Modifier = Modifier,
    like: (Pack) -> Unit,
) {
    if (!pack.canLike) return
    val label = stringResource(if (pack.likedByMe) R.string.pack_unlike else R.string.pack_like, pack.title)
    Box(
        modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .toggleable(pack.likedByMe, enabled = !pending, role = Role.Checkbox) { like(pack) },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .background(AppTheme.colors.posterScrim, CircleShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painterResource(R.drawable.decision_heart),
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = if (pack.likedByMe) AppTheme.colors.holidayBadge else AppTheme.colors.onPoster,
            )
            AppText(pack.likesCount.toString(), style = AppTheme.typography.button, color = AppTheme.colors.onPoster)
        }
    }
}
