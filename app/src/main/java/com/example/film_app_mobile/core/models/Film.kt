package com.example.film_app_mobile.core.models

data class Film(
    val id: Long,
    val title: String,
    val description: String,
    val posterUrl: String?,
    val year: Int?,
    val director: String?,
    val actors: List<String>,
    val durationMinutes: Int?,
    val genres: List<String>,
    val rating: Double? = null,
    val ratingSource: String? = null,
    val premiere: String? = null,
    val countries: List<String> = emptyList(),
    val ageRating: String? = null,
    val watchOnline: List<WatchOnline> = emptyList(),
    val userRating: Double? = null,
    val userVotes: Long? = null,
    val viewerRating: Int? = null,
    val personPhotos: Map<String, String> = emptyMap(),
)

data class WatchOnline(val name: String, val url: String?, val logoUrl: String?)
