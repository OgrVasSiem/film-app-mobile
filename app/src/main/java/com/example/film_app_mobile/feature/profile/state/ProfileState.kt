package com.example.film_app_mobile.feature.profile.state

import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.presentation.RequestStatus
import com.example.film_app_mobile.core.models.Profile

data class ProfileState(
    val protecting: Boolean = false,
    val request: RequestStatus = RequestStatus.Idle,
    val totals: Map<com.example.film_app_mobile.core.models.ContentType, Map<String, Long>> =
        emptyMap(),
    val jointMatches: Map<com.example.film_app_mobile.core.models.ContentType, List<Film>> =
        emptyMap(),
    val profile: Profile? = null,
)
