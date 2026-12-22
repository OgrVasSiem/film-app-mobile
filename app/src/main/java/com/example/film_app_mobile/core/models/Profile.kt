package com.example.film_app_mobile.core.models

data class Profile(
    val id: Long,
    val login: String,
    val premium: Boolean,
    val adsEnabled: Boolean,
    val passwordProtected: Boolean,
    val streakDays: Int,
    val loginChangeRequired: Boolean = false,
    val activeDays: List<String> = emptyList(),
    val avatarId: String? = null,
    val avatarUrl: String? = null,
    val totalDays: Int = 0,
)

data class Avatar(val avatarId: String, val avatarUrl: String)
