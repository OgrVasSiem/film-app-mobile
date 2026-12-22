package com.example.film_app_mobile.feature.review.state

import com.example.film_app_mobile.core.models.Catalog
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.presentation.RequestStatus

data class ReviewState(
    val contentType: ContentType = ContentType.FILM,
    val request: RequestStatus = RequestStatus.Idle,
    val catalog: Catalog? = null,
    val pendingLikes: Set<Long> = emptySet(),
    val hasPremium: Boolean? = null,
    val exhausted: DeckSource? = null,
)
