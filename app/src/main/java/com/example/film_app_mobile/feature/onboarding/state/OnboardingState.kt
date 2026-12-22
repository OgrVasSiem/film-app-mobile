package com.example.film_app_mobile.feature.onboarding.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.presentation.RequestStatus

internal data class OnboardingState(
    val cards: List<Film> = emptyList(),
    val request: RequestStatus = RequestStatus.Idle,
    val step: Int = 0,
    val attempt: Int = 0,
    val wrong: Boolean = false,
    val type: ContentType? = null,
)
