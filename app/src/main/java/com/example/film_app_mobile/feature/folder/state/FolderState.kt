package com.example.film_app_mobile.feature.folder.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.LibraryFolder
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.presentation.RequestStatus

data class FolderState(
    val contentType: ContentType? = null,
    val request: RequestStatus = RequestStatus.Idle,
    val detailStatus: String? = null,
    val detail: FilmDto? = null,
    val ratingFor: FilmDto? = null,
    val cards: List<FilmDto> = emptyList(),
    val cursor: String? = null,
    val status: String? = null,
    val savingDecision: Boolean = false,
    val genre: String? = null,
    val sort: String = "ADDED_DESC",
    val pageError: Int? = null,
    val paging: Boolean = false,
) {
    // Совпадения приходят целиком в порядке от новых к старым.
    val visibleCards: List<FilmDto> by lazy {
        if (status != LibraryFolder.JOINT.name) return@lazy cards
        val matches = if (genre == null) cards else cards.filter { genre in it.genres }
        when (sort) {
            "ADDED_ASC" -> matches.asReversed()
            "YEAR_ASC" -> matches.sortedBy { it.year ?: Int.MAX_VALUE }
            "YEAR_DESC" -> matches.sortedByDescending { it.year ?: Int.MIN_VALUE }
            else -> matches
        }
    }
}
