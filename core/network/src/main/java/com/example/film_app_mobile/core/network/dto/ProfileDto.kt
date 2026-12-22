@file:OptIn(kotlinx.serialization.InternalSerializationApi::class)

package com.example.film_app_mobile.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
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

@Serializable
data class AvatarDto(val avatarId: String, val avatarUrl: String)

@Serializable data class LoginAvailability(val login: String, val available: Boolean)
