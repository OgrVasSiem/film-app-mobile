package com.example.film_app_mobile.feature.deck.state

import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.presentation.RequestStatus

data class DeckState(
    val deck: DeckSource? = null,
    val packKey: PackPageKey? = null,
    val contentType: ContentType = ContentType.FILM,
    val request: RequestStatus = RequestStatus.Idle,
    val detail: Film? = null,
    val cards: List<Film> = emptyList(),
    val cursor: String? = null,
    val decisions: Map<Long, String> = emptyMap(),
    val openingCount: Long? = null,
    val personalRemaining: Long? = null,
    val training: Boolean = false,
    val completed: Boolean = false,
    val previous: Film? = null,
    val catalog: Catalog? = null,
    val batch: Int = 0,
    val reward: DeckReward? = null,
) {
    val undo: Long?
        get() = previous?.id

    val personalSection: CatalogSection?
        get() = catalog?.sections?.find { it.key == "FOR_YOU" }

    val sessionDecisions: Int
        get() = decisions.size
}
