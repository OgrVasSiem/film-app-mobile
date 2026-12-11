package com.example.film_app_mobile.ui.model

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
)
