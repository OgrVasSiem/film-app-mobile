package com.example.film_app_mobile.feature.author.state

import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.Pack
import com.example.film_app_mobile.core.models.PackPageKey
import com.example.film_app_mobile.presentation.RequestStatus

internal data class AuthorState(
    val key: PackPageKey? = null,
    val pack: Pack? = null,
    val pendingLike: Boolean = false,
    val items: List<Film> = emptyList(),
    val loaded: Boolean = false,
    val cursor: String? = null,
    val seenCursors: Set<String> = emptySet(),
    val request: RequestStatus = RequestStatus.Idle,
    val paging: RequestStatus = RequestStatus.Idle,
)
