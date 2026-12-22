package com.example.film_app_mobile.feature.library.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.presentation.RequestStatus
import com.example.film_app_mobile.core.models.Film

data class LibraryState(
    val contentType: ContentType? = null,
    val request: RequestStatus = RequestStatus.Idle,
    val sections: Map<String, List<Film>> = emptyMap(),
    val totals: Map<String, Long> = emptyMap(),
    val detail: Film? = null,
    val jointGroups: List<JointGroup> = emptyList(),
    val selectedGroup: String? = null,
    val confirmingClear: Boolean = false,
    val jointMatches: List<Film> = emptyList(),
    val archiveCount: Long = 0,
)
