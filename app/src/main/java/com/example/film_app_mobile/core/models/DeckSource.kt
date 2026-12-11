package com.example.film_app_mobile.core.models

import androidx.annotation.StringRes
import com.example.film_app_mobile.R
import kotlinx.serialization.Serializable

@Serializable
sealed interface DeckSource {
    @Serializable data object Personal : DeckSource

    @Serializable data class Periodic(val period: Period) : DeckSource

    @Serializable data class Editorial(val packId: Long) : DeckSource
}

@Serializable
enum class Period(@StringRes val title: Int) {
    DAY(R.string.daily_selection),
    HOLIDAY(R.string.holiday_selection),
    MONTH(R.string.current_month_selection),
}
