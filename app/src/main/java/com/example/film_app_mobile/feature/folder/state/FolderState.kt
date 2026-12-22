package com.example.film_app_mobile.feature.folder.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.LibraryFolder
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.presentation.RequestStatus

data class FolderState(
    val contentType: ContentType? = null,
    val request: RequestStatus = RequestStatus.Idle,
    val detailStatus: String? = null,
    val detail: Film? = null,
    val ratingFor: Film? = null,
    val cards: List<Film> = emptyList(),
    val cursor: String? = null,
    val status: String? = null,
    val savingDecision: Boolean = false,
    val groups: List<JointGroup> = emptyList(),
    val groupKey: String? = null,
    val confirmingClear: Boolean = false,
    val genre: String? = null,
    val sort: String = "ADDED_DESC",
    val pageError: Int? = null,
    val paging: Boolean = false,
) {
    val visibleCards: List<Film> by lazy {
        if (status != LibraryFolder.JOINT.name) return@lazy cards
        val source = cards.forGroup(groups, groupKey)
        val matches = if (genre == null) source else source.filter { genre in it.genres }
        when (sort) {
            "ADDED_ASC" -> matches.asReversed()
            "YEAR_ASC" -> matches.sortedBy { it.year ?: Int.MAX_VALUE }
            "YEAR_DESC" -> matches.sortedByDescending { it.year ?: Int.MIN_VALUE }
            else -> matches
        }
    }
}
