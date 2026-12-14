package com.example.film_app_mobile.core.models

import androidx.annotation.StringRes
import com.example.film_app_mobile.R

enum class Mood(@StringRes val label: Int) {
    GRIPPING(R.string.mood_gripping),
    COZY(R.string.mood_cozy),
    FUNNY(R.string.mood_funny),
    ANY(R.string.mood_any),
    EMOTIONAL(R.string.mood_emotional),
    DARK(R.string.mood_dark),
    SMART(R.string.mood_smart),
    EPIC(R.string.mood_epic),
    ;

    val query: String?
        get() = if (this == ANY) null else name

    companion object {
        fun from(value: String?): Mood =
            entries.firstOrNull { it.name == value } ?: ANY
    }
}
