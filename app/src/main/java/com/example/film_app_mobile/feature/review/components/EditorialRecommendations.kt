package com.example.film_app_mobile.feature.review.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.PackHeart
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Pack

@Composable
internal fun EditorialRecommendations(
    packs: List<Pack>,
    pending: Boolean = false,
    pendingLikes: Set<Long> = emptySet(),
    like: (Pack) -> Unit = {},
    open: (Pack) -> Unit,
) {
    if (!pending && packs.isEmpty()) return
    Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        AppText(
            stringResource(R.string.editorial_recommendations),
            style = AppTheme.typography.title,
        )

        val rows = if (pending || packs.size > 2) 2 else 1
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = (maxWidth - 14.dp) / 1.6f
            val coverHeight = width * .64f
            LazyHorizontalGrid(
                rows = GridCells.Fixed(rows),
                modifier =
                    Modifier.fillMaxWidth()
                        .height(coverHeight * rows + 14.dp * (rows - 1)),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (pending)
                    items(4) {
                        ContentSlot(
                            Modifier.width(width).height(coverHeight)
                        )
                    }
                items(packs, key = { it.id }) { pack ->
                    EditorialCard(
                        pack = pack,
                        modifier = Modifier.width(width).height(coverHeight),
                        pending = pack.id in pendingLikes,
                        like = like,
                        open = open,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialCard(
    pack: Pack,
    modifier: Modifier,
    pending: Boolean,
    like: (Pack) -> Unit,
    open: (Pack) -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val premiumBrush =
        Brush.linearGradient(
            listOf(
                AppTheme.colors.gold,
                AppTheme.colors.swipeDislike,
                AppTheme.colors.later,
            )
        )
    Box(
        modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .then(
                if (pack.locked) Modifier.background(premiumBrush)
                else Modifier.background(AppTheme.colors.surface)
            )
            .clickable { open(pack) }
            .then(
                if (pack.locked) Modifier.padding(2.5.dp)
                else Modifier.border(1.dp, AppTheme.colors.border, shape)
            )
    ) {
        Box(
            Modifier.fillMaxSize()
                .clip(if (pack.locked) RoundedCornerShape(15.dp) else shape)
                .background(AppTheme.colors.surface)
        ) {
            if (!pack.coverUrl.isNullOrBlank()) {
                Poster(pack.coverUrl, Modifier.fillMaxSize(), ContentScale.Crop)
            } else {
                Box(
                    Modifier.fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    AppTheme.colors.backgroundSecondary,
                                    AppTheme.colors.surface,
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.sheet_clapperboard),
                        null,
                        Modifier.size(44.dp),
                        tint = AppTheme.colors.accent,
                    )
                }
            }

            Box(
                Modifier.fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            .35f to Color.Black.copy(alpha = 0f),
                            1f to Color.Black.copy(alpha = .72f),
                        )
                    )
            )

            if (pack.locked) {
                Box(
                    Modifier.align(Alignment.Center)
                        .size(44.dp)
                        .shadow(10.dp, CircleShape)
                        .background(premiumBrush, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.pack_lock),
                        stringResource(R.string.pack_premium_label),
                        Modifier.size(22.dp),
                        tint = Color.White,
                    )
                }
            }
            PackHeart(pack, pending, Modifier.align(Alignment.TopStart).padding(start = 8.dp), like)
            if (pack.finished) {
                CompletedBadge(Modifier.align(Alignment.TopEnd))
            }

            AppText(
                pack.title,
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = AppTheme.typography.button.copy(fontSize = 15.sp, lineHeight = 19.sp),
                color = Color.White,
            )
        }
    }
}

@Composable
internal fun CompletedBadge(modifier: Modifier) {
    Row(
        modifier
            .padding(10.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = .55f))
            .border(1.dp, AppTheme.colors.swipeLike.copy(alpha = .6f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.pack_medal),
            null,
            Modifier.size(16.dp),
            tint = Color.Unspecified,
        )
        AppText(
            stringResource(R.string.pack_done_label),
            color = AppTheme.colors.swipeLike,
            style = AppTheme.typography.caption.copy(fontSize = 12.sp, lineHeight = 16.sp),
        )
    }
}
