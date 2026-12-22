package com.example.film_app_mobile.components.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.ads.DeckAd
import com.example.film_app_mobile.ads.rememberNativeDeckAd
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.presentation.RequestStatus
import kotlin.math.abs

@Composable
internal fun SwipeScreen(
    title: String,
    subtitle: String?,
    cards: List<Film>,
    type: ContentType,
    status: RequestStatus,
    premium: Boolean,
    adsEnabled: Boolean,
    decisions: Int,
    back: () -> Unit,
    open: (Long) -> Unit,
    choose: (Film, String, () -> Unit) -> Unit,
    action: @Composable () -> Unit,
    horizontalOnly: Boolean = false,
    undo: (() -> Unit)? = null,
    error: Int? = null,
    remaining: Long? = null,
    loadAd: @Composable () -> DeckAd? = { rememberNativeDeckAd() },
) {
    var lastAd by rememberSaveable { mutableIntStateOf(0) }
    val slot = upcomingAd(decisions)
    val dismissAd = { lastAd = maxOf(lastAd, slot) }
    var drag by remember(cards.firstOrNull()?.id, lastAd) { mutableFloatStateOf(0f) }
    var down by remember(cards.firstOrNull()?.id, lastAd) { mutableFloatStateOf(0f) }
    val ad = rememberSwipeAd(
        enabled = adsEnabled,
        decisions = decisions,
        lastAd = lastAd,
        remaining = remaining,
        visibleCards = cards.size,
        moving = drag != 0f || down != 0f,
        load = loadAd,
        skip = dismissAd,
    )
    val adIndex = if (ad != null) slot - decisions else -1
    val tint = when {
        adIndex == 0 -> AppTheme.colors.accent
        down > 0 -> AppTheme.colors.watched
        down < 0 -> AppTheme.colors.later
        drag > 0 -> AppTheme.colors.swipeLike
        else -> AppTheme.colors.swipeDislike
    }
    val background =
        lerp(AppTheme.colors.background, tint, maxOf(abs(down), abs(drag)).coerceAtMost(1f) * .28f)

    Scaffold(
        containerColor = background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Box(
                modifier = Modifier
                    .background(background)
                    .statusBarsPadding()
            ) {
                AppTopBar(
                    title = title,
                    subtitle = subtitle,
                    background = background,
                    back = back,
                    action = action
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            error?.let {
                AppText(
                    text = stringResource(it),
                    color = AppTheme.colors.swipeDislike
                )
            }

            if (cards.isEmpty()) {
                if (status == RequestStatus.Success) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AppText(stringResource(R.string.empty_list))
                    }
                } else SwipeSkeleton(horizontalOnly)
            } else DeckCarousel(
                cards = cards,
                status = status,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("swipe-deck"),
                type = type,
                premium = premium,
                horizontalOnly = horizontalOnly,
                progress = { drag = it },
                downwardProgress = { down = it },
                openDetail = open,
                undo = undo,
                ad = ad,
                adIndex = adIndex,
                dismissAd = dismissAd,
                choose = choose,
            )
        }
    }
}
