package com.example.film_app_mobile.feature.library.botomSheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppBottomSheet
import com.example.film_app_mobile.components.PosterRating
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.components.RatingStarsDialog
import com.example.film_app_mobile.components.SheetCloseButton
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.resources.russianQuantity
import com.example.film_app_mobile.ui.model.Film

// Детали фильма по спеке AI-дизайнера (2026-12-14):
// герой (постер + заголовок + мета + жанры) → крестовина решений из 4 кнопок →
// панель оценок (зрители / своя, установка только через алерт) → «О фильме» →
// инфо-панель 2×2 → «Где смотреть онлайн» → «В ролях».
@Composable
internal fun FilmDetailSheet(
    film: Film,
    type: ContentType = ContentType.FILM,
    folder: String? = null,
    dismiss: () -> Unit,
    status: String? = null,
    rate: ((Int?) -> Unit)? = null,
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

        // Герой: постер + заголовок + мета + возрастной чип + жанры.
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            DetailPoster(film)
            Column(
                Modifier.weight(1f).padding(top = 4.dp),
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
                            Modifier.background(AppTheme.colors.textField, CircleShape)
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
                                genre,
                                Modifier.background(AppTheme.colors.surface, CircleShape)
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

        // Решения: 4 кнопки сеткой, активная залита своим цветом.
        if (decide != null) {
            DecisionGrid(status = status, decide = decide)
        }

        RatingsPanel(film = film, rate = rate)

        // «О фильме» с разворотом.
        if (film.description.isNotBlank()) {
            var expanded by remember(film.id) { mutableStateOf(false) }
            Column(
                Modifier.fillMaxWidth().panel().padding(16.dp),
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
                )
                if (film.description.length > 140) {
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

        // Инфо-панель 2×2.
        val premiere = remember(film.premiere) {
            formatPremiere(film.premiere, java.util.Locale.getDefault())
        }
        val infoCells =
            listOfNotNull(
                film.countries.filter(String::isNotBlank)
                    .joinToString(", ")
                    .takeIf(String::isNotEmpty)
                    ?.let { R.string.detail_country to it },
                premiere?.let { R.string.detail_premiere_label to it },
                film.director?.takeIf(String::isNotBlank)
                    ?.let { R.string.detail_director to it },
                film.durationMinutes?.let {
                    R.string.detail_runtime to stringResource(type.durationLabel, it)
                },
            )
        if (infoCells.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().panel().padding(16.dp),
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

        // Где смотреть онлайн.
        val watch = film.watchOnline.filter { it.name.isNotBlank() }
        if (watch.isNotEmpty()) {
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            Column(
                Modifier.fillMaxWidth().panel().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppText(
                    stringResource(R.string.detail_where_watch),
                    style = AppTheme.typography.cardTitle,
                )
                watch.forEach { service ->
                    Row(
                        Modifier.fillMaxWidth()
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
                            Modifier.size(28.dp).background(AppTheme.colors.gold, CircleShape),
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

        // В ролях.
        val actors = film.actors.filter(String::isNotBlank).take(5)
        if (actors.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().panel().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppText(
                    stringResource(R.string.detail_cast),
                    style = AppTheme.typography.cardTitle,
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    actors.forEach { actor ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier.size(36.dp)
                                    .background(AppTheme.colors.textField, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppText(
                                    actor.trim().split(Regex("\\s+")).take(2)
                                        .mapNotNull { it.firstOrNull()?.uppercase() }
                                        .joinToString(""),
                                    style = AppTheme.typography.button,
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
private fun DecisionGrid(status: String?, decide: (String) -> Unit) {
    var current by remember { mutableStateOf<String?>(null) }
    val active = status ?: current
    val buttons =
        listOf(
            DecisionButton("WONT_WATCH", R.drawable.decision_cross, R.string.decide_wont_short, AppTheme.colors.wontWatch, AppTheme.colors.onWontWatch),
            DecisionButton("WATCHED", R.drawable.decision_eye, R.string.decide_watched_short, AppTheme.colors.watched, AppTheme.colors.onWatched),
            DecisionButton("WILL_WATCH", R.drawable.decision_heart, R.string.decide_will_short, AppTheme.colors.willWatch, AppTheme.colors.onWillWatch),
            DecisionButton("LATER", R.drawable.material_schedule, R.string.decide_later_short, AppTheme.colors.later, AppTheme.colors.onLater),
        )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        buttons.forEach { button ->
            val isActive = active == button.key
            Column(
                Modifier.weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isActive) button.tint else AppTheme.colors.surface
                    )
                    .then(
                        if (isActive) Modifier
                        else Modifier.border(1.dp, AppTheme.colors.border, RoundedCornerShape(14.dp))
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
                    tint =
                        if (isActive || button.key == "WATCHED") button.onTint
                        else button.tint,
                )
                AppText(
                    stringResource(button.label),
                    style = AppTheme.typography.caption,
                    color =
                        if (isActive) button.onTint else AppTheme.colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

private data class DecisionButton(
    val key: String,
    val icon: Int,
    val label: Int,
    val tint: androidx.compose.ui.graphics.Color,
    val onTint: androidx.compose.ui.graphics.Color,
)

@Composable
private fun RatingsPanel(film: Film, rate: ((Int?) -> Unit)?) {
    if (film.userRating == null && rate == null) return
    val context = androidx.compose.ui.platform.LocalContext.current
    var dialog by remember(film.id) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .panel()
            .height(IntrinsicSize.Min),
    ) {
        Column(
            Modifier.weight(1f).padding(12.dp),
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
        Box(Modifier.width(1.dp).fillMaxHeight().background(AppTheme.colors.border))
        Column(
            Modifier.weight(1f)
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
            AppText(
                film.viewerRating?.toString() ?: "—",
                style = AppTheme.typography.accountTitle,
                color = AppTheme.colors.gold,
            )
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

    var expanded by androidx.compose.runtime.saveable.rememberSaveable(film.id) { mutableStateOf(false) }
    val openLabel = stringResource(R.string.open_full_poster)
    Box(
        Modifier.width(116.dp).aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(14.dp))
            .background(AppTheme.colors.textField)
            .border(1.dp, AppTheme.colors.border, RoundedCornerShape(14.dp))
            .then(
                if (url != null) Modifier.semantics { contentDescription = film.title }
                    .clickable(role = Role.Button, onClickLabel = openLabel) { expanded = true }
                else Modifier
            )
    ) {
        Poster(url, Modifier.fillMaxSize(), ContentScale.Crop)
        PosterRating(film.rating, Modifier.align(Alignment.TopStart))
    }
    if (expanded && url != null) {
        Dialog(
            onDismissRequest = { expanded = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) {
                Poster(url, Modifier.fillMaxSize().semantics { contentDescription = film.title }, ContentScale.Fit)
                SheetCloseButton(
                    dismiss = { expanded = false },
                    modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun Modifier.panel(): Modifier {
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
