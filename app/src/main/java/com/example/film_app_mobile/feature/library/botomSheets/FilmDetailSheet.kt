package com.example.film_app_mobile.feature.library.botomSheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppBottomSheet
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.ui.model.Film

@Composable
internal fun FilmDetailSheet(
    film: Film,
    type: ContentType = ContentType.FILM,
    folder: String? = null,
    dismiss: () -> Unit,
    status: String? = null,
    decide: ((String) -> Unit)? = null,
) {
    AppBottomSheet(dismiss) {
        folder?.let {
            Row(
                Modifier.background(AppTheme.colors.surface, CircleShape)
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
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            film.posterUrl?.takeIf(String::isNotBlank)?.let { url ->
                Poster(
                    url,
                    Modifier.width(120.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(14.dp)),
                    ContentScale.Crop,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppText(film.title, style = AppTheme.typography.title)
                if (decide != null) {
                    var current by remember(film.id) { mutableStateOf(status) }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppText(
                            stringResource(R.string.detail_status),
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for ((key, icon, label) in
                                listOf(
                                    Triple(
                                        "WONT_WATCH",
                                        R.drawable.decision_cross,
                                        R.string.wont_watch,
                                    ),
                                    Triple(
                                        "WILL_WATCH",
                                        R.drawable.decision_heart,
                                        R.string.will_watch,
                                    ),
                                    Triple("WATCHED", R.drawable.decision_eye, R.string.watched),
                                )) {
                                val tint =
                                    when (key) {
                                        "WILL_WATCH" -> AppTheme.colors.willWatch
                                        "WONT_WATCH" -> AppTheme.colors.wontWatch
                                        else -> AppTheme.colors.accent
                                    }
                                val isCurrent = (status ?: current) == key
                                Box(
                                    Modifier.size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrent) tint.copy(alpha = .22f)
                                            else AppTheme.colors.transparent
                                        )
                                        .clickable(
                                            enabled = !isCurrent,
                                            role = Role.Button,
                                        ) {
                                            if (status == null) current = key
                                            decide(key)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        Modifier.size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCurrent) tint
                                                else AppTheme.colors.surface
                                            )
                                            .border(
                                                1.dp,
                                                if (isCurrent) tint else AppTheme.colors.border,
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painterResource(icon),
                                            stringResource(label),
                                            Modifier.size(18.dp),
                                            tint =
                                                if (isCurrent) AppTheme.colors.onDecision
                                                else AppTheme.colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                val meta =
                    listOfNotNull(
                            film.year?.toString(),
                            film.durationMinutes?.let { stringResource(type.durationLabel, it) },
                            film.rating?.let { stringResource(R.string.detail_stars, it) },
                        )
                        .joinToString(" · ")
                if (meta.isNotBlank())
                    AppText(
                        meta,
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary,
                    )
                val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
                remember(film.premiere, locale) { formatPremiere(film.premiere, locale) }?.let {
                    date ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.material_calendar_today),
                            null,
                            Modifier.size(14.dp),
                            tint = AppTheme.colors.textSecondary,
                        )
                        AppText(
                            date,
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }

        if (film.description.isNotBlank()) {
            AppText(
                film.description,
                style = AppTheme.typography.body,
                color = AppTheme.colors.textPrimary.copy(alpha = .9f),
            )
        }

        val genres = film.genres.filter(String::isNotBlank)
        if (genres.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                genres.forEach { genre ->
                    AppText(
                        genre,
                        Modifier.background(AppTheme.colors.surface, CircleShape)
                            .border(1.dp, AppTheme.colors.border, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.accent,
                    )
                }
            }
        }
        film.director?.takeIf(String::isNotBlank)?.let { director ->
            Row(
                Modifier.fillMaxWidth().detailPanel().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.sheet_clapperboard),
                    null,
                    Modifier.size(40.dp)
                        .background(AppTheme.colors.sheet, CircleShape)
                        .padding(10.dp),
                    tint = AppTheme.colors.accent,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(
                        stringResource(R.string.detail_director),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary,
                    )
                    AppText(director, style = AppTheme.typography.body)
                }
            }
        }
        val actors = film.actors.filter(String::isNotBlank).take(5)
        if (actors.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppText(
                    stringResource(R.string.detail_cast),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                )
                Column(Modifier.fillMaxWidth().detailPanel().padding(horizontal = 12.dp)) {
                    actors.forEachIndexed { index, actor ->
                        if (index > 0) HorizontalDivider(color = AppTheme.colors.border)
                        Row(
                            Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(32.dp).background(AppTheme.colors.sheet, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppText(
                                    actor.trim().take(1),
                                    style = AppTheme.typography.caption,
                                    color = AppTheme.colors.accent,
                                )
                            }
                            AppText(actor, style = AppTheme.typography.body)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.detailPanel(): Modifier {
    val shape = RoundedCornerShape(14.dp)
    return background(AppTheme.colors.surface, shape).border(1.dp, AppTheme.colors.border, shape)
}

private fun formatPremiere(raw: String?, locale: java.util.Locale): String? {
    val value = raw?.trim()?.substringBefore('T') ?: return null
    if (!value.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) return null
    val parser =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).apply { isLenient = false }
    val date = parser.parse(value, java.text.ParsePosition(0)) ?: return null
    return java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG, locale).format(date)
}
