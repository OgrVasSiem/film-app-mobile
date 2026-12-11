package com.example.film_app_mobile.feature.folder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppMenu
import com.example.film_app_mobile.components.AppMenuItem
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun FolderFilters(
    genres: List<String>,
    genre: String?,
    sort: String,
    apply: (String?, String) -> Unit,
) {
    val orders =
        listOf(
            "ADDED_DESC" to R.string.added_desc,
            "ADDED_ASC" to R.string.added_asc,
            "YEAR_DESC" to R.string.year_desc,
            "YEAR_ASC" to R.string.year_asc,
        )
    var genresOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
    ) {
        Box {
            FilterIcon(
                icon = R.drawable.ic_genre,
                description = stringResource(R.string.filter_genre_cd),
                active = genre != null,
            ) {
                genresOpen = true
            }
            AppMenu(genresOpen, { genresOpen = false }) {
                AppMenuItem(stringResource(R.string.all_genres), genre == null) {
                    genresOpen = false
                    apply(null, sort)
                }
                genres.forEach { value ->
                    AppMenuItem(value.replaceFirstChar(Char::uppercase), value == genre) {
                        genresOpen = false
                        apply(value, sort)
                    }
                }
            }
        }
        Box {
            FilterIcon(
                icon = R.drawable.ic_sort,
                description = stringResource(R.string.filter_sort_cd),
                active = sort != "ADDED_DESC",
            ) {
                sortOpen = true
            }
            AppMenu(sortOpen, { sortOpen = false }) {
                orders.forEach { (key, label) ->
                    AppMenuItem(stringResource(label), key == sort) {
                        sortOpen = false
                        apply(genre, key)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterIcon(icon: Int, description: String, active: Boolean, open: () -> Unit) {
    Box(
        Modifier.size(44.dp)
            .clip(CircleShape)
            .background(if (active) AppTheme.colors.accent else AppTheme.colors.surface)
            .border(1.dp, if (active) AppTheme.colors.accent else AppTheme.colors.border, CircleShape)
            .clickable(role = Role.Button, onClick = open),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            description,
            Modifier.size(20.dp),
            tint = if (active) AppTheme.colors.onAccent else AppTheme.colors.accent,
        )
    }
}
