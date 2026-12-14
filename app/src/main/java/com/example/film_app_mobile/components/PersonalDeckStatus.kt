package com.example.film_app_mobile.components

import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.network.dto.CatalogSection
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.delay

internal fun remainingSeconds(end: Instant, now: Instant): Long =
    ((end - now).inWholeMilliseconds.coerceAtLeast(0) + 999) / 1000

@Composable
internal fun PersonalDeckStatus(section: CatalogSection, premium: Boolean = false) {
    val end =
        remember(section.state, section.nextRefreshAt, premium) {
            if (!premium && section.state == "EXHAUSTED") parseDeadline(section.nextRefreshAt) else null
        }
    val message =
        when {
            section.state == "READY" && section.availableCount > 0 ->
                stringResource(R.string.personal_remaining, section.availableCount)
            section.state == "NEEDS_SELECTION" ->
                stringResource(R.string.recommendations_need_selection)
            end != null ->
                key(end) {
                    val seconds by
                        produceState(remainingSeconds(end, Clock.System.now())) {
                            do {
                                value = remainingSeconds(end, Clock.System.now())
                                if (value > 0) delay(1000)
                            } while (value > 0)
                        }
                    if (seconds > 0)
                        stringResource(R.string.personal_countdown, seconds / 60, seconds % 60)
                    else stringResource(R.string.personal_refreshing)
                }
            else -> stringResource(R.string.personal_empty)
        }
    AppText(
        message,
        style = AppTheme.typography.body,
        color = if (end != null) AppTheme.colors.accent else AppTheme.colors.textSecondary,
    )
}
