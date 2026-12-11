package com.example.film_app_mobile.core.models

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.film_app_mobile.R

enum class ContentType(
    val apiKey: String,
    @StringRes val value: Int,
    @DrawableRes val icon: Int,
    @StringRes val recommendationTitle: Int,
    @StringRes val dailyReturn: Int,
    @StringRes val dailyReady: Int,
    @StringRes val archiveHint: Int,
    @StringRes val durationLabel: Int,
) {
    FILM(
        apiKey = "films",
        value = R.string.content_films,
        icon = R.drawable.ic_film_tab,
        recommendationTitle = R.string.single_film_recommendation,
        dailyReturn = R.string.daily_return,
        dailyReady = R.string.daily_ready,
        archiveHint = R.string.archive_hint,
        durationLabel = R.string.duration,
    ),
    SERIES(
        apiKey = "series",
        value = R.string.content_series,
        icon = R.drawable.ic_series_tab,
        recommendationTitle = R.string.single_series_recommendation,
        dailyReturn = R.string.daily_return_series,
        dailyReady = R.string.daily_ready_series,
        archiveHint = R.string.archive_series_hint,
        durationLabel = R.string.episode_minutes,
    ),
}
