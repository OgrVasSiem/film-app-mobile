package com.example.film_app_mobile.feature.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.CatalogSection
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.resources.russianQuantity

@Composable
internal fun SectionsForYou(
    posters: List<String?>,
    section: CatalogSection,
    open: (DeckSource) -> Unit,
    modifier: Modifier = Modifier,
    premium: Boolean = false,
    type: ContentType = ContentType.FILM,
    rewardAvailable: Boolean = false,
    reward: () -> Unit = {},
) {
    val intro = section.state == "NEEDS_SELECTION"
    val ready = section.state == "READY" && section.availableCount > 0
    val spent = section.state == "EXHAUSTED" && rewardAvailable && !premium
    if (!intro && !ready && !spent) return

    val paid = premium && ready
    val colors = AppTheme.colors
    val background = when {
        spent -> Modifier.blockGradient(
            120, 0f to colors.blockBronze, .52f to colors.blockSurface, 1f to colors.blockBlue,
        ).blockGlow(colors.blockPeach.copy(.4f), 60.dp, 10.dp, 119.dp)
        paid -> Modifier.blockGradient(
            120, 0f to colors.blockPremium, .45f to colors.blockBlue,
            1f to lerp(colors.blockBlue, colors.blockPurple, .55f / .70f),
        ).blockGlow(colors.blockPeach.copy(.32f), 70.dp, 10.dp, 119.dp)
        else -> Modifier.blockGradient(
            120, 0f to colors.blockPurple, (if (intro) .48f else .50f) to colors.blockBlue,
            1f to colors.blockSurface,
        ).then(
            if (intro) Modifier.blockGlow(colors.blockIce.copy(.35f), 30.dp, 0.dp, 109.dp, false)
            else Modifier.blockGlow(colors.blockIce.copy(.38f), 70.dp, 10.dp, 119.dp)
        )
    }

    BoxWithConstraints(
        modifier.fillMaxWidth().heightIn(min = 180.dp)
            .blockSurface()
            .then(background)
            .clickable(role = Role.Button) {
                if (spent) reward() else open(DeckSource.Personal)
            },
    ) {
        val textWidth = if (spent) 186.dp else 176.dp
        val width = (maxWidth - 32.dp - textWidth).coerceIn(72.dp, 150.dp)
        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 180.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f).padding(start = 20.dp, end = 4.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (spent) 6.dp else 8.dp),
            ) {
                ForYouHeading(spent, paid)
                when {
                    intro -> Introduction(type)
                    spent -> AppText(
                        text = stringResource(R.string.for_you_reward_hint),
                        modifier = Modifier.widthIn(max = 170.dp),
                        style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 19.25.sp),
                        color = AppTheme.colors.onPoster.copy(.80f),
                    )
                    else -> ReadySelection(type, section.availableCount.toInt(), paid)
                }
                ForYouAction(intro, paid, spent)
            }
            ScaledArtwork(150.dp, 176.dp, width) {
                if (ready) PosterFan(posters, paid) else MysteryDeck(spent)
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun ForYouHeading(spent: Boolean, paid: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (spent) 6.dp else 8.dp),
    ) {
        AppText(
            text = stringResource(R.string.for_you_label),
            style = AppTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp,
            ),
            color = if (spent) AppTheme.colors.blockPeach else AppTheme.colors.blockIce,
        )
        if (paid) ForYouBadge()
    }
}

@Composable
private fun Introduction(type: ContentType) {
    AppText(
        text = stringResource(R.string.for_you_intro),
        style = AppTheme.typography.title.copy(fontSize = 20.sp, lineHeight = 25.sp),
        color = AppTheme.colors.onPoster,
    )
    AppText(
        text = stringResource(
            if (type == ContentType.FILM) R.string.for_you_intro_films else R.string.for_you_intro_series
        ),
        modifier = Modifier.widthIn(max = 168.dp),
        style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 19.25.sp),
        color = AppTheme.colors.onPoster.copy(.75f),
    )
}

@Composable
private fun ReadySelection(type: ContentType, count: Int, paid: Boolean) {
    AppText(
        text = stringResource(if (type == ContentType.FILM) R.string.for_you_films else R.string.for_you_series),
        modifier = Modifier.widthIn(max = 170.dp),
        style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 19.25.sp),
        color = AppTheme.colors.onPoster.copy(.80f),
    )
    val tint = if (paid) AppTheme.colors.blockPeach else AppTheme.colors.blockIce
    val context = LocalContext.current
    val remaining = remember(context, type, count) {
        context.russianQuantity(
            if (type == ContentType.FILM) R.plurals.for_you_movies_left else R.plurals.for_you_series_left,
            count,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        BlockIcon(R.drawable.ic_block_layers_13, tint)
        AppText(
            text = if (paid) stringResource(R.string.for_you_updated) else remaining,
            style = AppTheme.typography.caption.copy(
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
            ),
            color = tint,
        )
    }
}

@Composable
private fun ForYouAction(intro: Boolean, paid: Boolean, spent: Boolean) {
    val colors = AppTheme.colors
    BlockAction(
        text = stringResource(
            when {
                intro -> R.string.for_you_start
                spent -> R.string.for_you_reward
                paid -> R.string.for_you_continue
                else -> R.string.for_you_open
            }
        ),
        icon = when {
            intro || spent -> R.drawable.ic_block_play_14
            else -> R.drawable.ic_block_arrow_right_14
        },
        colors = if (spent || paid) listOf(colors.blockPeach, colors.blockOrange)
            else listOf(colors.blockIce, colors.blockIce),
        tint = if (spent || paid) colors.blockOnGold else colors.blockOnIce,
        leading = spent,
        horizontalPadding = if (spent) 8.dp else 14.dp,
        modifier = Modifier.padding(top = if (spent) 6.dp else 4.dp),
    )
}
