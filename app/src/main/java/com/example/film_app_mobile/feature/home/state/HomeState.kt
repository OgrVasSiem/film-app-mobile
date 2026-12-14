package com.example.film_app_mobile.feature.home.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Mood
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.presentation.RequestStatus

data class HomeState(
    val contentType: ContentType? = null,
    val request: RequestStatus = RequestStatus.Idle,
    val hasPremium: Boolean? = null,
    val periodsExpanded: Boolean = false,
    val detail: FilmDto? = null,
    val streak: Int? = null,
    val weekActivity: List<String> = emptyList(),
    val previewPosters: Map<String, List<String?>> = emptyMap(),
    val catalog: CatalogDto? = null,
    val single: FilmPick? = null,
    val mood: Mood = Mood.ANY,
    val laterCount: Long? = null,
)
