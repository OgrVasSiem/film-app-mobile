package com.example.film_app_mobile.feature.deck.botomSheets

import androidx.compose.runtime.Composable
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.feature.deck.DeckViewModel
import com.example.film_app_mobile.feature.deck.state.DeckState

@Composable
internal fun DeckFilmSheet(state: DeckState, deck: DeckSource, viewModel: DeckViewModel) {
    val film = state.detail ?: return
    FilmDetailSheet(
        film = film,
        type = state.contentType,
        dismiss = viewModel::dismissDetails,
        rate = { viewModel.rate(film.id, it) },
        decide = { viewModel.choose(state.contentType, deck, film.id, it) },
    )
}
