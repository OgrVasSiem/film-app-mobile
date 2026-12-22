package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import com.example.film_app_mobile.core.resources.russianQuantity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.dialogs.AppAlertDialog
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)

private fun weekDates(): List<Calendar> {
    val monday =
        Calendar.getInstance().apply {
            val offset = (get(Calendar.DAY_OF_WEEK) + 5) % 7
            add(Calendar.DAY_OF_YEAR, -offset)
        }
    return (0..6).map { day ->
        (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, day) }
    }
}

// Until the backend exposes per-day activity, a live streak is assumed to end today.
internal fun activeWeekDays(streakDays: Int, activeDays: List<String>): Set<String> {
    if (activeDays.isNotEmpty()) return activeDays.toSet()
    val today = Calendar.getInstance()
    return (0 until streakDays)
        .map { (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -it) } }
        .map { isoFormat.format(it.time) }
        .toSet()
}

@Composable
internal fun WeekActivityRow(streakDays: Int, activeDays: List<String>, small: Boolean = false) {
    val active = activeWeekDays(streakDays, activeDays)
    val today = isoFormat.format(Calendar.getInstance().time)
    val labels =
        listOf(
            R.string.week_mon,
            R.string.week_tue,
            R.string.week_wed,
            R.string.week_thu,
            R.string.week_fri,
            R.string.week_sat,
            R.string.week_sun,
        )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        weekDates().forEachIndexed { index, date ->
            val iso = isoFormat.format(date.time)
            val isToday = iso == today
            val hasFire = iso in active
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppText(
                    stringResource(labels[index]),
                    style = AppTheme.typography.caption,
                    color = if (isToday) AppTheme.colors.accent else AppTheme.colors.textSecondary,
                )
                Box(
                    Modifier.size(if (small) 26.dp else 34.dp)
                        .background(
                            if (hasFire) AppTheme.colors.goldSurface else AppTheme.colors.surface,
                            CircleShape,
                        )
                        .then(
                            if (isToday)
                                Modifier.border(1.dp, AppTheme.colors.accent, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasFire)
                        Icon(
                            painterResource(R.drawable.ic_fire_streak),
                            null,
                            Modifier.size(if (small) 15.dp else 20.dp),
                            tint = AppTheme.colors.gold,
                        )
                    else
                        Box(
                            Modifier.size(if (small) 5.dp else 7.dp)
                                .background(AppTheme.colors.border, CircleShape)
                        )
                }
            }
        }
    }
}

@Composable
internal fun StreakDialog(
    visible: Boolean,
    streakDays: Int,
    activeDays: List<String>,
    dismiss: () -> Unit,
) {
    AppAlertDialog(
        visible = visible,
        title = stringResource(R.string.profile_streak_title),
        text =
            LocalContext.current.russianQuantity(R.plurals.profile_days, streakDays) +
                    " " +
                    stringResource(R.string.streak_week_hint),
        icon = R.drawable.ic_fire_streak,
        iconTint = AppTheme.colors.gold,
        dismiss = dismiss,
    ) {
        WeekActivityRow(streakDays, activeDays)
    }
}
