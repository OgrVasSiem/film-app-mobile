package com.example.film_app_mobile.feature.home.state

import com.example.film_app_mobile.core.models.ContentType

internal data class EntryState(
    val roomType: ContentType? = null,
    val joining: Boolean = false,
    val code: String = "",
    val busy: Boolean = false,
    val error: Int? = null,
    val previousRoom: Long? = null,
) {
    val confirming get() = previousRoom != null
}
