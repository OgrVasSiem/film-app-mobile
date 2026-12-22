package com.example.film_app_mobile.components.botomSheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.components.PosterRating
import com.example.film_app_mobile.components.RatingStars
import com.example.film_app_mobile.components.dialogs.AppDialog
import com.example.film_app_mobile.components.dialogs.RatingStarsDialog
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DecisionButton
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.credits
import com.example.film_app_mobile.core.resources.russianQuantity
import com.example.film_app_mobile.feature.library.components.FilmCredits
import com.example.film_app_mobile.utils.extention.panel
import com.example.film_app_mobile.utils.formatters.formatPremiere
import java.util.Locale

@Composable
internal fun FilmDetailSheet(
    film: Film?,
    type: ContentType = ContentType.FILM,
    folder: String? = null,
    status: String? = null,
    dismiss: () -> Unit,
    rate: ((Int?) -> Unit)? = null,
    decide: ((String) -> Unit)? = null,
) {
    AppBottomSheet(
        visible = film != null,
        dismiss = dismiss,
    ) {
        if (film != null) {
            FilmDetailContent(
                film = film,
                type = type,
                folder = folder,
                status = status,
                rate = rate,
                decide = decide,
            )
        }
    }
}

@Composable
private fun FilmDetailContent(
    film: Film,
    type: ContentType = ContentType.FILM,
    folder: String? = null,
    status: String? = null,
    rate: ((Int?) -> Unit)? = null,
    decide: ((String) -> Unit)? = null,
) {
    folder?.let {
        Row(
            modifier = Modifier
                .background(AppTheme.colors.surface, CircleShape)
                .border(1.dp, AppTheme.colors.border, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_library),
                null,
                Modifier.size(16.dp),
                tint = AppTheme.colors.accent,
            )
            AppText(it, style = AppTheme.typography.caption)
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DetailPoster(film)

        Column(
            Modifier
                .weight(1f)
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(film.title, style = AppTheme.typography.title)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val meta =
                    listOfNotNull(
                        film.year?.toString(),
                        film.durationMinutes?.let {
                            stringResource(type.durationLabel, it)
                        },
                    )
                        .joinToString(" · ")
                if (meta.isNotBlank())
                    AppText(
                        meta,
                        style = AppTheme.typography.body,
                        color = AppTheme.colors.textSecondary,
                    )
                film.ageRating?.takeIf(String::isNotBlank)?.let { age ->
                    AppText(
                        age,
                        Modifier
                            .background(AppTheme.colors.textField, CircleShape)
                            .border(1.dp, AppTheme.colors.border, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        style = AppTheme.typography.caption,
                    )
                }
            }

            val genres = film.genres.filter(String::isNotBlank)

            if (genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    genres.forEach { genre ->
                        AppText(
                            text = genre,
                            Modifier
                                .background(AppTheme.colors.surface, CircleShape)
                                .border(1.dp, AppTheme.colors.border, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.accent,
                        )
                    }
                }
            }
        }
    }

    if (decide != null) {
        DecisionGrid(status = status, decide = decide)
    }

    RatingsPanel(
        film = film,
        rate = rate
    )

    if (film.description.isNotBlank()) {
        var expanded by remember(film.id, film.description) { mutableStateOf(false) }
        var clipped by remember(film.id, film.description) { mutableStateOf(false) }
        Column(
            Modifier
                .fillMaxWidth()
                .panel()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(
                stringResource(R.string.detail_about),
                style = AppTheme.typography.cardTitle,
            )
            AppText(
                film.description,
                style = AppTheme.typography.synopsis,
                color = AppTheme.colors.textPrimary.copy(alpha = .9f),
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    if (!expanded) {
                        clipped = layout.hasVisualOverflow ||
                            (0 until layout.lineCount).any(layout::isLineEllipsized)
                    }
                },
            )
            if (expanded || clipped) {
                AppText(
                    stringResource(
                        if (expanded) R.string.detail_collapse else R.string.detail_expand
                    ),
                    Modifier.clickable(role = Role.Button) { expanded = !expanded },
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.accent,
                )
            }
        }
    }

    val premiere = remember(film.premiere) {
        formatPremiere(film.premiere, Locale.getDefault())
    }

    val infoCells =
        listOfNotNull(
            film.countries.filter(String::isNotBlank)
                .joinToString(", ")
                .takeIf(String::isNotEmpty)
                ?.let { R.string.detail_country to it },
            premiere?.let { R.string.detail_premiere_label to it },
            film.durationMinutes?.let {
                R.string.detail_runtime to stringResource(type.durationLabel, it)
            },
        )

    if (infoCells.isNotEmpty()) {
        Column(
            Modifier
                .fillMaxWidth()
                .panel()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            infoCells.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEachIndexed { index, (label, value) ->
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            AppText(
                                stringResource(label),
                                style = AppTheme.typography.caption,
                                color = AppTheme.colors.textSecondary,
                            )
                            AppText(value, style = AppTheme.typography.body)
                        }
                        if (index == 0) Spacer(Modifier.width(12.dp))
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    val watch = film.watchOnline.filter { it.name.isNotBlank() }
    if (watch.isNotEmpty()) {
        val uriHandler = LocalUriHandler.current
        Column(
            Modifier
                .fillMaxWidth()
                .panel()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(
                stringResource(R.string.detail_where_watch),
                style = AppTheme.typography.cardTitle,
            )
            watch.forEach { service ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppTheme.colors.textField)
                        .clickable(
                            enabled = !service.url.isNullOrBlank(),
                            role = Role.Button,
                        ) {
                            service.url?.takeIf(String::isNotBlank)?.let { url ->
                                runCatching { uriHandler.openUri(url) }
                            }
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .background(AppTheme.colors.gold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppText(
                            service.name.trim().take(1),
                            style = AppTheme.typography.button,
                            color = AppTheme.colors.onGold,
                        )
                    }

                    AppText(service.name, Modifier.weight(1f), style = AppTheme.typography.body)

                    Icon(
                        painterResource(R.drawable.material_arrow_forward),
                        null,
                        Modifier.size(18.dp),
                        tint = AppTheme.colors.textSecondary,
                    )
                }
            }
        }
    }

    val people = remember(film) { film.credits() }

    if (people.isNotEmpty()) {
        FilmCredits(
            people, Modifier
                .fillMaxWidth()
                .panel()
                .padding(16.dp)
        )
    }
}

@Composable
private fun DecisionGrid(status: String?, decide: (String) -> Unit) {
    var current by remember { mutableStateOf<String?>(null) }
    val active = status ?: current
    val buttons =
        listOf(
            DecisionButton(
                "WONT_WATCH",
                R.drawable.decision_cross,
                R.string.decide_wont_short,
                AppTheme.colors.wontWatch,
                AppTheme.colors.onWontWatch
            ),
            DecisionButton(
                "WATCHED",
                R.drawable.decision_eye,
                R.string.decide_watched_short,
                AppTheme.colors.watched,
                AppTheme.colors.onWatched
            ),
            DecisionButton(
                "WILL_WATCH",
                R.drawable.decision_heart,
                R.string.decide_will_short,
                AppTheme.colors.willWatch,
                AppTheme.colors.onWillWatch
            ),
            DecisionButton(
                "LATER",
                R.drawable.material_schedule,
                R.string.decide_later_short,
                AppTheme.colors.later,
                AppTheme.colors.onLater
            ),
        )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        buttons.forEach { button ->
            val isActive = active == button.key
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isActive) button.tint else AppTheme.colors.surface
                    )
                    .then(
                        if (isActive) Modifier
                        else Modifier.border(
                            1.dp,
                            AppTheme.colors.border,
                            RoundedCornerShape(14.dp)
                        )
                    )
                    .clickable(
                        enabled = !isActive,
                        role = Role.Button,
                    ) {
                        if (status == null) current = button.key
                        decide(button.key)
                    }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Icon(
                    painterResource(button.icon),
                    stringResource(button.label),
                    Modifier.size(20.dp),
                    tint = when {
                        isActive ->
                            button.onTint

                        button.key == "WATCHED" ->
                            AppTheme.colors.textSecondary

                        else ->
                            button.tint
                    },
                )

                AppText(
                    stringResource(button.label),
                    style = AppTheme.typography.caption,
                    color = if (isActive) button.onTint else AppTheme.colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RatingsPanel(
    film: Film,
    rate: ((Int?) -> Unit)?
) {
    if (film.userRating == null && film.viewerRating == null && rate == null) return
    val context = LocalContext.current
    var dialog by remember(film.id) { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .panel()
            .height(IntrinsicSize.Min),
    ) {
        Column(
            Modifier
                .weight(1f)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppText(
                stringResource(R.string.detail_user_rating),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    painterResource(R.drawable.material_star),
                    null,
                    Modifier.size(20.dp),
                    tint = AppTheme.colors.gold,
                )
                AppText(
                    film.userRating?.let { stringResource(R.string.rating_value, it) } ?: "—",
                    style = AppTheme.typography.accountTitle,
                    color = AppTheme.colors.gold,
                )
            }
            film.userVotes?.takeIf { it > 0 }?.let { votes ->
                AppText(
                    context.russianQuantity(R.plurals.rating_votes, votes.toInt()),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                )
            }
        }

        Box(
            Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(AppTheme.colors.border)
        )

        Column(
            Modifier
                .weight(1f)
                .then(
                    if (rate != null)
                        Modifier.clickable(role = Role.Button) { dialog = true }
                    else Modifier
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppText(
                stringResource(R.string.rating_own_label),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
            )

            RatingStars(film.viewerRating, Modifier.widthIn(max = 120.dp))

            if (rate != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AppText(
                        stringResource(R.string.rating_change),
                        style = AppTheme.typography.button,
                        color = AppTheme.colors.accent,
                    )

                    Icon(
                        painterResource(R.drawable.material_arrow_forward),
                        null,
                        Modifier.size(14.dp),
                        tint = AppTheme.colors.accent,
                    )
                }
            }
        }
    }

    if (dialog) {
        RatingStarsDialog(
            filmTitle = film.title,
            current = film.viewerRating,
            save = { value -> rate?.invoke(value) },
            dismiss = { dialog = false },
        )
    }
}

@Composable
private fun DetailPoster(film: Film) {
    val url = film.posterUrl?.takeIf(String::isNotBlank)
    if (url == null && film.rating == null) return

    var expanded by rememberSaveable(film.id) { mutableStateOf(false) }
    val openLabel = stringResource(R.string.open_full_poster)
    Box(
        Modifier
            .width(116.dp)
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(14.dp))
            .background(AppTheme.colors.textField)
            .border(1.dp, AppTheme.colors.border, RoundedCornerShape(14.dp))
            .then(
                if (url != null) Modifier
                    .semantics { contentDescription = film.title }
                    .clickable(role = Role.Button, onClickLabel = openLabel) { expanded = true }
                else Modifier
            )
    ) {
        Poster(url, Modifier.fillMaxSize(), ContentScale.Crop)
        PosterRating(film.rating, Modifier.align(Alignment.TopStart))
    }
    if (expanded && url != null) {
        AppDialog(
            visible = expanded,
            dismiss = { expanded = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(AppTheme.colors.background)
            ) {
                Poster(
                    url,
                    Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = film.title },
                    ContentScale.Fit
                )

                SheetCloseButton(
                    dismiss = { expanded = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(8.dp),
                )
            }
        }
    }
}
