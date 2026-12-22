package com.example.film_app_mobile.feature.folder.botomSheets

import androidx.compose.runtime.Composable
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet

@Composable
internal fun FolderFilmSheet(
    type: ContentType,
    film: Film?,
    folder: String? = null,
    status: String? = null,
    decide: (Long, String) -> Unit = { _, _ -> },
    rate: (Long, Int?) -> Unit = { _, _ -> },
    dismiss: () -> Unit,
) {
    film?.let {
        FilmDetailSheet(
            it,
            type,
            folder,
            dismiss = dismiss,
            status = status,
            rate = { value -> rate(it.id, value) },
        ) { target ->
            decide(it.id, target)
        }
    }
}
