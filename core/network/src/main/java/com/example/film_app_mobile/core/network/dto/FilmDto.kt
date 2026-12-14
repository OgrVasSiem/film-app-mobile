@file:OptIn(kotlinx.serialization.InternalSerializationApi::class)

package com.example.film_app_mobile.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class FilmDto(
    val id: Long,
    val title: String,
    val description: String,
    val posterUrl: String?,
    val year: Int?,
    val director: String?,
    val actors: List<String>,
    val durationMinutes: Int?,
    val genres: List<String>,
    val rating: RatingDto? = null,
    val premiereDate: String? = null,
    val contentType: String = "films",
    val countries: List<String> = emptyList(),
    val ageRating: String? = null,
    val watchOnline: List<WatchOnlineDto>? = null,
    val userRating: UserRatingDto? = null,
    val viewerRating: Int? = null,
    val personPhotos: Map<String, String> = emptyMap(),
)

@Serializable data class RatingDto(val source: String, val value: Double, val votes: Long? = null)

@Serializable data class UserRatingDto(val value: Double, val votes: Long? = null)

@Serializable data class RatingBody(val rating: Int)

@Serializable
data class WatchOnlineDto(
    val name: String,
    val url: String? = null,
    val logoUrl: String? = null,
)
