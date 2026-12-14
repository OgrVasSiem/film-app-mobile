package com.example.film_app_mobile.data.mapper

import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.ui.model.*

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
