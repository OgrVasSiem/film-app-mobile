package com.example.film_app_mobile.feature.home.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.network.dto.CatalogSection
import com.example.film_app_mobile.core.resources.russianQuantity

@Composable
internal fun HomeDaily(
    period: Period,
    open: (DeckSource) -> Unit,
    section: CatalogSection?,
    type: ContentType = ContentType.FILM,
    onExhausted: () -> Unit = {},
) {
    val (label, icon, color) =
        when (period) {
            Period.DAY ->
                Triple(R.string.day_badge, R.drawable.material_wb_sunny, AppTheme.colors.dayBadge)
            Period.HOLIDAY ->
                Triple(
                    R.string.holiday_badge,
                    R.drawable.material_auto_awesome,
                    AppTheme.colors.holidayBadge,
                )
            Period.MONTH ->
                Triple(
                    R.string.month_badge,
                    R.drawable.material_calendar_today,
                    AppTheme.colors.monthBadge,
                )
        }
    val completed = section?.state == "EXHAUSTED"
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.size(240.dp, 160.dp)
            .clip(shape)
            .background(AppTheme.colors.surface)
            .border(1.dp, color.copy(alpha = .6f), shape)
            .clickable(enabled = section?.state == "READY" || section?.state == "EXHAUSTED") {
                if (section?.state == "EXHAUSTED") onExhausted()
                else open(DeckSource.Periodic(period))
            }
    ) {
        if (section == null)
            com.example.film_app_mobile.components.ContentSlot(Modifier.matchParentSize())
        else Poster(section.coverUrl, Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Spacer(
            Modifier.matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AppTheme.colors.posterScrim.copy(alpha = .22f),
                            AppTheme.colors.posterScrim,
                        )
                    )
                )
        )
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.background(color, CircleShape).padding(horizontal = 9.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(icon),
                    null,
                    Modifier.size(15.dp),
                    tint = AppTheme.colors.onAccent,
                )
                AppText(
                    stringResource(label),
                    color = AppTheme.colors.onAccent,
                    style = AppTheme.typography.button,
                )
            }
            Icon(
                painterResource(
                    if (completed) R.drawable.material_check_circle
                    else R.drawable.material_arrow_forward
                ),
                if (completed) stringResource(R.string.pack_done_label) else null,
                Modifier.size(28.dp)
                    .background(AppTheme.colors.posterScrim, CircleShape)
                    .padding(5.dp),
                tint = if (completed) AppTheme.colors.swipeLike else AppTheme.colors.onPoster,
            )
        }
        val context = androidx.compose.ui.platform.LocalContext.current
        val dayDate = rememberDayDate(section?.periodStart)
        Column(
            Modifier.align(Alignment.BottomStart).padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            AppText(
                if (period == Period.DAY && dayDate != null) dayDate
                else section?.title?.takeIf { it.isNotBlank() } ?: stringResource(period.title),
                color = AppTheme.colors.onPoster,
                style = AppTheme.typography.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
                if (period == Period.DAY && !completed && section != null)
                    context.russianQuantity(
                        R.plurals.day_cards_left,
                        section.availableCount.toInt(),
                    )
                else
                    stringResource(
                        when (period) {
                            Period.DAY -> if (completed) type.dailyReturn else type.dailyReady
                            Period.HOLIDAY -> R.string.holiday_subtitle
                            Period.MONTH -> R.string.month_subtitle
                        }
                    )
            AppText(
                subtitle,
                color = AppTheme.colors.textSecondary,
                style = AppTheme.typography.caption,
            )
        }
    }
}

@Composable
private fun rememberDayDate(periodStart: String?): String? {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    return androidx.compose.runtime.remember(periodStart, locale) {
        val value = periodStart?.trim()?.substringBefore('T') ?: return@remember null
        val parser =
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).apply { isLenient = false }
        val date = parser.parse(value, java.text.ParsePosition(0)) ?: return@remember null
        java.text.SimpleDateFormat("d MMMM", locale).format(date)
    }
}
