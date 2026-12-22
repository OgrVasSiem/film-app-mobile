package com.example.film_app_mobile.components.deck

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.film_app_mobile.R
import com.example.film_app_mobile.ads.DeckAd
import com.example.film_app_mobile.components.DecisionControls
import com.example.film_app_mobile.components.PosterRating
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.presentation.RequestStatus
import kotlin.math.abs
import kotlinx.coroutines.launch

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

@Composable
internal fun DeckCarousel(
    cards: List<Film>,
    status: RequestStatus,
    modifier: Modifier,
    downwardProgress: (Float) -> Unit = {},
    progress: (Float) -> Unit = {},
    openDetail: ((Long) -> Unit)? = null,
    type: ContentType = ContentType.FILM,
    premium: Boolean = false,
    horizontalOnly: Boolean = false,
    undo: (() -> Unit)? = null,
    ad: DeckAd? = null,
    adIndex: Int = -1,
    dismissAd: () -> Unit = {},
    choose: (Film, String, () -> Unit) -> Unit,
) {
    val current = cards.firstOrNull()
    val showingAd = adIndex == 0
    val busy = !showingAd && status.busy

    val scope = key(current?.id, showingAd) { rememberCoroutineScope() }
    val latestBusy by rememberUpdatedState(busy)
    var position by remember(current?.id, showingAd) { mutableFloatStateOf(0f) }
    var vertical by remember(current?.id, showingAd) { mutableStateOf(false) }

    var settling by remember(current?.id, showingAd) { mutableStateOf(false) }
    val enabled = !busy && !settling
    val commit by rememberUpdatedState(choose)
    val skip by rememberUpdatedState(dismissAd)

    SideEffect {
        progress(if (vertical) 0f else position)
        downwardProgress(if (vertical) position else 0f)
    }

    fun settle(
        target: Float,
        decision: String?
    ) {
        current ?: return

        if (settling || latestBusy) return
        if (target != 0f) vertical = decision == "WATCHED" || decision == "LATER"

        settling = true

        scope.launch {
            animate(
                initialValue = position,
                targetValue = target,
                animationSpec = tween(220)
            ) { value, _ -> position = value }

            if (target == 0f) {
                position = 0f
                settling = false
            } else if (showingAd) {
                skip()
            } else if (decision != null) {
                commit(current, decision) {
                    scope.launch {
                        animate(
                            initialValue = position,
                            targetValue = 0f,
                            animationSpec = tween(200)
                        ) { value, _ ->
                            position = value
                        }
                        settling = false
                    }
                }
            }
        }
    }

    val turn by rememberUpdatedState<(Float, String?) -> Unit> { target, decision ->
        settle(
            target = target,
            decision = decision
        )
    }

    val decisionColor =
        if (showingAd) AppTheme.colors.accent
        else if (vertical && position < 0f) AppTheme.colors.later
        else if (vertical) AppTheme.colors.watched
        else if (position > 0f) AppTheme.colors.swipeLike
        else AppTheme.colors.swipeDislike

    BoxWithConstraints(
        modifier = modifier
            .background(
                lerp(
                    AppTheme.colors.background,
                    decisionColor,
                    (abs(position) * .9f).coerceAtMost(1f) * .22f,
                )
            )
            .clipToBounds()
            .pointerInput(current?.id, showingAd, enabled) {
                if (enabled) {
                    try {
                        trackDeckSwipe(
                            horizontalOnly = horizontalOnly,
                            move = { down, fraction ->
                                vertical = down
                                position = fraction
                            },
                            release = { decision ->
                                val target =
                                    when (decision) {
                                        null -> 0f
                                        "WONT_WATCH" -> -1f
                                        "LATER" -> -1f
                                        else -> 1f
                                    }
                                turn(target, decision)
                            },
                        )
                    } finally {
                        if (!settling) position = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val cardWidth = minOf(
            maxWidth * .92f,
            maxHeight * .95f * 2f / 3f
        )

        val cardHeight = cardWidth * 1.5f
        val lift = abs(position).coerceIn(0f, 1f)
        val shape = RoundedCornerShape(26.dp)
        val layers = minOf(cards.size + (if (ad == null) 0 else 1), 3)

        for (index in layers - 1 downTo 0) {
            val film = when {
                index == adIndex -> null
                adIndex in 0 until index -> cards[index - 1]
                else -> cards[index]
            }
            key(film?.id) {
                Box(
                    modifier = Modifier
                        .size(cardWidth, cardHeight)
                        .zIndex((layers - index).toFloat())
                        .graphicsLayer {
                            when (index) {
                                0 -> {
                                    translationX =
                                        if (vertical) 0f else position * size.width * 1.15f
                                    translationY =
                                        if (vertical) position * size.height * 1.1f else 0f
                                    rotationZ = if (vertical) 0f else position * 7f
                                }

                                1 -> {
                                    translationY = mix(22.dp.toPx(), 0f, lift)
                                    val s = mix(.94f, 1f, lift)
                                    scaleX = s
                                    scaleY = s
                                    alpha = mix(.85f, 1f, lift)
                                }

                                else -> {
                                    translationY = mix(44.dp.toPx(), 22.dp.toPx(), lift)
                                    val s = mix(.88f, .94f, lift)
                                    scaleX = s
                                    scaleY = s
                                    alpha = mix(.55f, .85f, lift)
                                }
                            }
                        }
                        .shadow(if (index == 0) 18.dp else 8.dp, shape)
                        .clip(shape)
                        .background(AppTheme.colors.surface)
                        .then(
                            if (premium && film != null)
                                Modifier.border(
                                    if (index == 0) 2.dp else 1.dp,
                                    AppTheme.colors.gold,
                                    shape,
                                )
                            else Modifier
                        )
                        .then(if (index == 0) Modifier else Modifier.clearAndSetSemantics {}),
                    contentAlignment = Alignment.Center,
                ) {
                    if (film == null) {
                        // Не привязываем NativeAdView, пока объявление полностью закрыто постером.
                        if (showingAd || lift > 0f) {
                            val tag = if (showingAd) "swipe-ad" else "swipe-ad-preview"
                            Box(Modifier.fillMaxSize().testTag(tag)) {
                                ad?.invoke(dismissAd)
                            }
                        }
                        return@Box
                    }
                    DeckPoster(
                        movie = film,
                        type = type,
                        enabled = index == 0 && enabled,
                        openDetail = openDetail
                    )

                    if (index == 0 && undo != null) {
                        IconButton(
                            onClick = undo,
                            enabled = enabled,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .background(AppTheme.colors.posterScrim, CircleShape),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_undo_swipe),
                                stringResource(R.string.deck_undo_vote),
                                tint = AppTheme.colors.onPoster,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(start = if (undo != null) 68.dp else 8.dp, end = 8.dp, top = 8.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        PosterRating(film.rating)
                        if (premium) PremiumBadge()
                    }
                }
            }
        }

        if (!showingAd && abs(position) > .02f) {
            val upward = vertical && position < 0f
            val stampAlpha = (abs(position) * 2.4f).coerceAtMost(1f)
            Row(
                modifier = Modifier
                    .align(
                        if (vertical) Alignment.TopCenter
                        else if (position > 0f) Alignment.TopEnd
                        else Alignment.TopStart
                    )
                    .padding(top = 22.dp, start = 18.dp, end = 18.dp)
                    .zIndex(5f)
                    .graphicsLayer {
                        alpha = stampAlpha
                        rotationZ = if (vertical) 0f else if (position > 0f) 10f else -10f
                        val s = mix(.85f, 1f, stampAlpha)
                        scaleX = s
                        scaleY = s
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(decisionColor.copy(alpha = .92f))
                    .border(2.dp, Color.White.copy(alpha = .3f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painterResource(
                        if (upward) R.drawable.material_schedule
                        else if (vertical) R.drawable.decision_eye
                        else if (position > 0f) R.drawable.decision_heart
                        else R.drawable.decision_cross
                    ),
                    null,
                    Modifier.size(20.dp),
                    tint =
                        if (upward) AppTheme.colors.onLater
                        else if (vertical) AppTheme.colors.onWatched
                        else AppTheme.colors.onDecision,
                )

                AppText(
                    stringResource(
                        if (upward) R.string.later_gesture
                        else if (vertical) R.string.watched
                        else if (position > 0f) R.string.like_gesture
                        else R.string.dislike_gesture
                    ),
                    style = AppTheme.typography.title,
                    color =
                        if (upward) AppTheme.colors.onLater
                        else if (vertical) AppTheme.colors.onWatched
                        else AppTheme.colors.onDecision,
                )
            }
        }
    }

    DecisionControls(
        enabled,
        progress = if (vertical) 0f else position,
        verticalProgress = if (vertical) position else 0f,
        large = true,
        horizontalOnly = horizontalOnly,
    ) { status ->
        settle(if (status == "WONT_WATCH" || status == "LATER") -1f else 1f, status)
    }
}

@Composable
private fun PremiumBadge() {
    Row(
        Modifier
            .padding(horizontal = 6.dp)
            .clip(CircleShape)
            .background(AppTheme.colors.gold)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painterResource(R.drawable.sheet_crown),
            null,
            Modifier.size(13.dp),
            tint = AppTheme.colors.onGold,
        )
        AppText(
            stringResource(R.string.pack_premium_label),
            maxLines = 1,
            style = AppTheme.typography.caption,
            color = AppTheme.colors.onGold,
        )
    }
}
