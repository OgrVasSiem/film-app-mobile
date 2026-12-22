package com.example.film_app_mobile.presentation

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.Pack
import com.example.film_app_mobile.data.repository.SectionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class PackActions(
    private val repository: SectionRepository,
    scope: CoroutineScope,
) {
    private val selected = MutableStateFlow<Film?>(null)
    val film = selected.asStateFlow()
    private val status = MutableStateFlow<RequestStatus>(RequestStatus.Idle)
    val feedback = status.asStateFlow()
    val request = ScreenRequest(scope) { status.value = it }

    fun reset() {
        selected.value = null
        request.reset()
    }

    fun like(type: ContentType, pack: Pack) = request.run {
        repository.setLiked(type, pack.id, !pack.likedByMe)
    }

    fun open(type: ContentType, id: Long) = request.run(autoRetry = true) {
        selected.value = repository.card(type, id)
    }

    fun decide(type: ContentType, id: Long, status: String) = request.run {
        repository.decide(type, id, status)
        selected.value = null
        request.continueWith { repository.catalog(type) }
    }

    fun rate(type: ContentType, id: Long, rating: Int?) = request.run {
        repository.rate(type, id, rating)
        selected.value = selected.value?.copy(viewerRating = rating)
    }

    fun close() {
        selected.value = null
    }
}
