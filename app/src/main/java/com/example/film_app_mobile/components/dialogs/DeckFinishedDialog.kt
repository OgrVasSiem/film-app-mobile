package com.example.film_app_mobile.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Catalog
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.Period

@Composable
internal fun DeckFinishedDialog(
    deck: DeckSource,
    type: ContentType,
    catalog: Catalog?,
    dismiss: () -> Unit,
    undo: (() -> Unit)? = null,
    premium: (() -> Unit)? = null,
    busy: Boolean = false,
    undoFailed: Boolean = false,
) {
    val period = (deck as? DeckSource.Periodic)?.period
    val section = catalog?.sections?.firstOrNull { it.key == period?.name }
    val title = when (deck) {
        DeckSource.Personal -> return
        is DeckSource.Editorial -> catalog?.packs?.find { it.id == deck.packId }?.title
            ?.takeIf { it.isNotBlank() }
            ?.let { stringResource(R.string.finished_editorial_title, it) }
            ?: stringResource(R.string.exhausted_title)
        is DeckSource.Periodic -> stringResource(
            when (deck.period) {
                Period.DAY -> R.string.finished_today_title
                Period.HOLIDAY -> R.string.finished_holiday_title
                Period.MONTH -> R.string.finished_month_title
            }
        )
    }
    val text = when (period) {
        Period.DAY -> stringResource(
            if (type == ContentType.SERIES) R.string.finished_today_series else R.string.finished_today_films
        )
        Period.HOLIDAY, Period.MONTH -> stringResource(
            if (period == Period.HOLIDAY) R.string.finished_holiday_body else R.string.finished_month_body,
            section?.title?.takeIf { it.isNotBlank() } ?: stringResource(period.title),
        )
        null -> stringResource(R.string.finished_editorial_body)
    }
    val (icon, color) = when (period) {
        Period.DAY -> R.drawable.material_wb_sunny to AppTheme.colors.dayBadge
        Period.HOLIDAY -> R.drawable.material_auto_awesome to AppTheme.colors.holidayBadge
        Period.MONTH -> R.drawable.material_calendar_today to AppTheme.colors.monthBadge
        null -> R.drawable.material_check_circle to AppTheme.colors.swipeLike
    }
    AppAlertDialog(
        title = title,
        text = text,
        icon = icon,
        iconTint = color,
        dismiss = { if (!busy) dismiss() },
        showDefaultAction = !busy,
    ) {
        if (undoFailed) {
            AppText(stringResource(R.string.finished_undo_failure), color = AppTheme.colors.swipeDislike)
        }
        if (undo != null) {
            AppText(
                stringResource(R.string.deck_undo_vote),
                modifier = Modifier
                    .clickable(enabled = !busy, role = Role.Button, onClick = undo)
                    .padding(10.dp),
                style = AppTheme.typography.button,
                color = AppTheme.colors.accent,
            )
        }
        if (premium != null) {
            AppText(
                stringResource(R.string.premium_cta_title),
                modifier = Modifier.clickable(role = Role.Button, onClick = premium).padding(10.dp),
                style = AppTheme.typography.button,
                color = AppTheme.colors.gold,
            )
        }
    }
}
