package com.example.film_app_mobile.feature.deck.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.presentation.RequestStatus

data class DeckState(
    val contentType: ContentType? = null,
    val request: RequestStatus = RequestStatus.Idle,
    val detail: FilmDto? = null,
    val cards: List<FilmDto> = emptyList(),
    val cursor: String? = null,
    val decisions: Map<Long, String> = emptyMap(),
    val openingCount: Long? = null,
    val completed: Boolean = false,
    val undo: Long? = null,
    val catalog: CatalogDto? = null,
    val deckState: String? = null,
) {
    val personalSection: CatalogSection?
        get() = catalog?.sections?.find { it.key == "FOR_YOU" }

    val sessionDecisions: Int
        get() = decisions.size
}
