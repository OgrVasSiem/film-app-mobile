package com.example.film_app_mobile.data.mapper

import com.example.film_app_mobile.core.models.Profile
import com.example.film_app_mobile.core.network.dto.*

internal fun ProfileDto.ui() =
    Profile(
        id,
        login,
        premium,
        adsEnabled,
        passwordProtected,
        streakDays,
        loginChangeRequired,
        activeDays,
        avatarId,
        avatarUrl,
        totalDays,
    )
