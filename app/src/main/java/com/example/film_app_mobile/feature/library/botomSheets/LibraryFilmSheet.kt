package com.example.film_app_mobile.feature.library.botomSheets

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.feature.library.LibraryViewModel
import com.example.film_app_mobile.feature.library.state.LibraryState

@Composable
internal fun LibraryFilmSheet(
    type: ContentType,
    state: LibraryState,
    viewModel: LibraryViewModel,
) {
    state.detail?.let { film ->
        val status =
            state.sections.entries.firstOrNull { (_, films) -> films.any { it.id == film.id } }?.key
        val folder =
            when (status) {
                "WILL_WATCH" -> stringResource(R.string.will_watch)
                "WATCHED" -> stringResource(R.string.watched)
                "WONT_WATCH" -> stringResource(R.string.archive_title)
                "LATER" -> stringResource(R.string.later_folder)
                else -> null
            }
        FilmDetailSheet(
            film = film,
            type = type,
            folder = folder,
            dismiss = viewModel::dismissDetails,
            status = status,
            rate = { value -> viewModel.rate(type, film.id, value) },
        ) { target ->
            viewModel.choose(type, film.id, target)
        }
    }
}
