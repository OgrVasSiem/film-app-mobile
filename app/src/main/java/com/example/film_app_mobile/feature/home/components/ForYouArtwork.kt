package com.example.film_app_mobile.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun BoxScope.PosterFan(posters: List<String?>, premium: Boolean) {
    val shape = RoundedCornerShape(12.dp)
    for (index in listOf(1, 2, 0)) {
        val front = index == 0
        val left = index == 1
        val url = posters.getOrNull(index)
        val tint = if (premium) AppTheme.colors.blockPeach else AppTheme.colors.onPoster
        Box(
            Modifier
                .offset(x = if (front) 24.dp else if (left) 0.dp else 66.dp, y = if (front) 8.dp else 34.dp)
                .rotate(if (front) -2f else if (left) -10f else 10f)
                .size(if (front) 102.dp else 84.dp, if (front) 153.dp else 126.dp)
                .shadow(12.dp, shape)
                .background(AppTheme.colors.blockLayer)
                .then(if (front) Modifier.border(2.dp, tint.copy(if (premium) .55f else .30f), shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when {
                !url.isNullOrBlank() -> Poster(url, Modifier.fillMaxSize(), ContentScale.Crop)
                posters.isEmpty() -> ContentSlot(Modifier.fillMaxSize())
                else -> BlockIcon(R.drawable.ic_block_clapperboard_20, tint.copy(.65f))
            }
        }
    }
    if (premium) ForYouBadge(Modifier.align(Alignment.TopEnd).offset(x = (-8).dp), cover = true)
}

@Composable
internal fun ForYouBadge(modifier: Modifier = Modifier, cover: Boolean = false) {
    val colors = AppTheme.colors
    Row(
        modifier
            .background(Brush.linearGradient(listOf(colors.blockPeach, colors.blockOrange)), CircleShape)
            .padding(horizontal = 8.dp, vertical = if (cover) 4.dp else 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BlockIcon(if (cover) R.drawable.ic_block_crown_12 else R.drawable.ic_block_crown_11, colors.blockOnGold)
        AppText(
            text = stringResource(R.string.for_you_premium),
            color = colors.blockOnGold,
            style = AppTheme.typography.caption.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
internal fun BoxScope.MysteryDeck(reward: Boolean) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val accent = if (reward) colors.blockPeach else colors.blockIce
    BlockIcon(
        R.drawable.ic_block_sparkles_16, accent,
        Modifier.offset(if (reward) 4.dp else 8.dp, if (reward) 10.dp else 6.dp),
    )
    BlockIcon(
        R.drawable.ic_block_star_13, colors.blockPeach,
        Modifier.offset(if (reward) 128.dp else 124.dp, if (reward) 21.dp else 22.dp),
    )
    repeat(2) { index ->
        Spacer(
            Modifier.offset(if (index == 0) 2.dp else 60.dp, 36.dp)
                .rotate(if (index == 0) -11f else 11f)
                .size(88.dp, 132.dp)
                .clip(shape)
                .blockGradient(
                    150,
                    0f to if (reward) colors.blockAmber else colors.blockLayer,
                    1f to if (reward) colors.blockBrown else colors.blockBlue,
                )
                .border(1.dp, if (reward) accent.copy(.4f) else colors.blockLayer, shape)
        )
    }
    Column(
        Modifier.offset(23.dp, 8.dp).rotate(-2f).size(104.dp, 156.dp)
            .shadow(18.dp, shape, ambientColor = accent, spotColor = accent)
            .blockGradient(
                155,
                0f to if (reward) colors.blockOrange else colors.blockPurple,
                .55f to if (reward) colors.blockBronze else colors.blockBlue,
                1f to if (reward) colors.blockBrown else colors.blockSurface,
            )
            .border(1.dp, if (reward) accent.copy(.55f) else colors.onPoster.copy(.25f), shape),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (reward) {
            BlockIcon(R.drawable.ic_block_play_14, accent, Modifier.size(40.dp))
        } else {
            AppText(
                stringResource(R.string.for_you_unknown),
                style = AppTheme.typography.title.copy(fontSize = 52.sp, lineHeight = 52.sp),
                color = colors.onPoster.copy(.95f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(colors.blockIce, colors.blockCoral, colors.blockPeach).forEach {
                    Spacer(Modifier.size(6.dp).background(it, CircleShape))
                }
            }
        }
        AppText(
            stringResource(R.string.for_you_cover),
            style = AppTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp,
            ),
            color = if (reward) accent else colors.onPoster.copy(.6f),
        )
    }
    if (!reward) BlockIcon(R.drawable.ic_block_sparkle_13, colors.blockCoral, Modifier.offset(101.dp, 145.dp))
}
