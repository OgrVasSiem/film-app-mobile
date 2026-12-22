package com.example.film_app_mobile.feature.home.state

import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Mood
import com.example.film_app_mobile.presentation.RequestStatus

data class HomeState(
    val contentType: ContentType? = null,
    val request: RequestStatus = RequestStatus.Idle,
    val hasPremium: Boolean? = null,
    val detail: Film? = null,
    val streak: Int? = null,
    val weekActivity: List<String> = emptyList(),
    val previewPosters: Map<String, List<String?>> = emptyMap(),
    val catalog: Catalog? = null,
    val single: FilmPick? = null,
    val mood: Mood = Mood.ANY,
    val showRating: Boolean = false,
    val laterCount: Long? = null,
)
