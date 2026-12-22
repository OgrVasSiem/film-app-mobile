package com.example.film_app_mobile.data.mapper

import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.WatchOnline
import com.example.film_app_mobile.core.network.dto.*

internal fun FilmDto.ui() =
    Film(
        id = id,
        title = title,
        description = description,
        posterUrl = posterUrl,
        year = year,
        director = director,
        actors = actors,
        durationMinutes = durationMinutes,
        genres = genres,
        rating = rating?.value,
        ratingSource = rating?.source,
        premiere = premiereDate,
        countries = countries,
        ageRating = ageRating,
        watchOnline = watchOnline.orEmpty().map { WatchOnline(it.name, it.url, it.logoUrl) },
        userRating = userRating?.value,
        userVotes = userRating?.votes,
        viewerRating = viewerRating,
        personPhotos = personPhotos,
    )
