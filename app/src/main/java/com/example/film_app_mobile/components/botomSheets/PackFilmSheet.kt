package com.example.film_app_mobile.components.botomSheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.components.TrackRequest
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.presentation.PackActions
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun PackFilmSheet(
    actions: PackActions,
    type: ContentType,
    status: RequestStatus,
    retry: () -> Unit,
) {
    val film by actions.film.collectAsStateWithLifecycle()
    val feedback by actions.feedback.collectAsStateWithLifecycle()
    if (feedback.error != null) TrackRequest(feedback, actions.request::retry)
    else TrackRequest(status, retry)
    film?.let { selected ->
        FilmDetailSheet(
            film = selected,
            type = type,
            dismiss = actions::close,
            rate = { actions.rate(type, selected.id, it) },
            decide = { actions.decide(type, selected.id, it) },
        )
    }
}
