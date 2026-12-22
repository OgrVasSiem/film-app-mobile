package com.example.film_app_mobile.feature.deck.components

import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.feature.deck.state.DeckState

@Composable
fun DeckState.resolveTitle(deck: DeckSource): String =
    when (deck) {
        DeckSource.Personal ->
            stringResource(R.string.home_evening)

        is DeckSource.Editorial ->
            catalog?.packs
                ?.find { it.id == deck.packId }
                ?.title.orEmpty()

        is DeckSource.Periodic ->
            catalog?.sections
                ?.firstOrNull { it.key == deck.period.name }
                ?.title
                ?.takeIf { it.isNotBlank() }
                ?: stringResource(deck.period.title)
    }

fun DeckState.isPremium(deck: DeckSource): Boolean =
    deck is DeckSource.Editorial &&
            catalog?.packs
                ?.find { it.id == deck.packId }
                ?.premium == true

