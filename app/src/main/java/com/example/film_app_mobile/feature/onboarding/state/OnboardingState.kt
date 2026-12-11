package com.example.film_app_mobile.feature.onboarding.state

import com.example.film_app_mobile.ui.model.Film
import com.example.film_app_mobile.core.models.ContentType

internal data class OnboardingState(
    val cards: List<Film> = emptyList(),
    val step: Int = 0,
    val loading: Boolean = true,
    val wrong: Boolean = false,
    val connectionFailed: Boolean = false,
    val failed: Boolean = false,
    val type: ContentType? = null,
)
