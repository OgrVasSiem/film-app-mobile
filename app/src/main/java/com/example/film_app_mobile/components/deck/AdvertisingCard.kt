package com.example.film_app_mobile.components.deck

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import com.example.film_app_mobile.ads.DeckAd

// Пятнадцать решений и одна реклама занимают шестнадцать позиций.
// Номер привязан к фильмам, поэтому сам показ не меняет счётчик решений.
private const val FilmsPerAd = 15

internal fun upcomingAd(decisions: Int): Int =
    ((decisions.coerceAtLeast(1) + FilmsPerAd - 1) / FilmsPerAd) * FilmsPerAd

internal fun needsSwipeAd(enabled: Boolean, decisions: Int, lastAd: Int) =
    enabled && decisions > lastAd && decisions == upcomingAd(decisions)

@Composable
internal fun rememberSwipeAd(
    enabled: Boolean,
    decisions: Int,
    lastAd: Int,
    remaining: Long?,
    visibleCards: Int,
    moving: Boolean,
    load: @Composable () -> DeckAd?,
    skip: () -> Unit,
): DeckAd? {
    val slot = upcomingAd(decisions)
    val distance = slot - decisions
    if (!enabled || slot <= lastAd || visibleCards == 0) return null
    if (remaining != null && remaining <= distance) return null

    // Один запрос на вставку. Готовое объявление входит в стопку ещё под 15-м фильмом.
    val ad = key(slot) { load() }
    if (distance > 1 || distance >= visibleCards) return null

    // Если пользователь уже увидел следующий фильм, поздний ответ не подменяет его.
    if (ad == null && (moving || needsSwipeAd(enabled, decisions, lastAd))) {
        SideEffect { skip() }
    }
    return ad
}
