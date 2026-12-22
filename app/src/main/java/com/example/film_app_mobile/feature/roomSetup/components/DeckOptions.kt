package com.example.film_app_mobile.feature.roomSetup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointPack
import com.example.film_app_mobile.feature.roomSetup.state.GenreOption

@Composable
internal fun GenreCard(
    option: GenreOption,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    select: (JointPack) -> Unit,
) {
    val (pack, genre) = option
    Column(
        modifier = modifier.heightIn(min = 96.dp).deckOption(selected, enabled) { select(pack) }
            .background(if (selected) AppTheme.colors.roomSelected else genre.background(AppTheme.colors))
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(genre.icon), null, Modifier.size(32.dp), genre.foreground(AppTheme.colors))
            Spacer(Modifier.weight(1f))
            if (pack.premium) PremiumMedal()
            if (selected) DeckCheck()
        }
        AppText(pack.title, style = RoomText.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun EditorialCard(pack: JointPack, selected: Boolean, enabled: Boolean, select: (JointPack) -> Unit) {
    Box(Modifier.size(148.dp, 104.dp).deckOption(selected, enabled) { select(pack) }) {
        Poster(pack.coverUrl, Modifier.matchParentSize(), ContentScale.Crop)
        val shade = AppTheme.colors.backgroundSecondary
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(AppTheme.colors.transparent, shade.copy(alpha = 0.4f), shade),
                ),
            ),
        )
        Row(Modifier.fillMaxWidth().padding(8.dp)) {
            if (pack.premium) PremiumMedal()
            Spacer(Modifier.weight(1f))
            if (selected) DeckCheck()
        }
        AppText(
            pack.title,
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            style = RoomText.label,
            color = AppTheme.colors.onPoster,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Modifier.deckOption(selected: Boolean, enabled: Boolean, click: () -> Unit): Modifier {
    val shape = RoundedCornerShape(20.dp)
    return clip(shape)
        .then(if (selected) Modifier.border(2.dp, AppTheme.colors.accent, shape) else Modifier)
        .selectable(selected, enabled, role = Role.RadioButton, onClick = click)
}

@Composable
internal fun DeckCheck() {
    Icon(
        painterResource(R.drawable.sheet_check),
        contentDescription = null,
        modifier = Modifier.size(20.dp).background(AppTheme.colors.accent, CircleShape).padding(3.dp),
        tint = AppTheme.colors.roomOnPrimary,
    )
}

@Composable
private fun PremiumMedal() {
    Icon(
        painterResource(R.drawable.room_medal),
        contentDescription = stringResource(R.string.joint_premium),
        modifier = Modifier.size(24.dp).background(AppTheme.colors.roomPremium, CircleShape).padding(5.dp),
        tint = AppTheme.colors.gold,
    )
}
