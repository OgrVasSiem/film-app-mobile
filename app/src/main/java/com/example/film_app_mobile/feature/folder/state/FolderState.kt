package com.example.film_app_mobile.feature.folder.state

import com.example.film_app_mobile.core.models.ContentType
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
)
