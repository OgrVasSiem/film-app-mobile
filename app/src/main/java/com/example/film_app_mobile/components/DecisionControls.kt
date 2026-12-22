package com.example.film_app_mobile.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

private fun buttonSize(large: Boolean) = if (large) 58.dp else 46.dp

private fun verticalOffset(large: Boolean, horizontalOnly: Boolean) =
    if (horizontalOnly) 10.dp else if (large) 52.dp else 44.dp

internal fun decisionControlsHeight(large: Boolean, horizontalOnly: Boolean) =
    verticalOffset(large, horizontalOnly) * 2 + buttonSize(large) + 8.dp

@Composable
internal fun DecisionControls(
    enabled: Boolean,
    progress: Float = 0f,
    verticalProgress: Float = 0f,
    large: Boolean = false,
    exclude: String? = null,
    horizontalOnly: Boolean = false,
    loading: Boolean = false,
    decide: (String) -> Unit,
) {
    val button = buttonSize(large)
    val icon = if (large) 26.dp else 20.dp
    val dx = if (large) 66.dp else 54.dp
    val dy = verticalOffset(large, horizontalOnly)
    Box(
        Modifier.fillMaxWidth().height(decisionControlsHeight(large, horizontalOnly)),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            val slot = Modifier.size(button).clip(CircleShape)
            ContentSlot(Modifier.offset(x = -dx).then(slot))
            ContentSlot(Modifier.offset(x = dx).then(slot))
            if (!horizontalOnly) {
                ContentSlot(Modifier.offset(y = -dy).then(slot))
                ContentSlot(Modifier.offset(y = dy).then(slot))
            }
            return@Box
        }
        // База джойстика в центре.
        Box(
            Modifier.size(button - 18.dp)
                .background(AppTheme.colors.surface, CircleShape)
                .border(1.dp, AppTheme.colors.border, CircleShape),
        )

        if (!horizontalOnly && "LATER" != exclude) {
            JoystickButton(
                modifier = Modifier.offset(y = -dy),
                size = button,
                iconSize = icon,
                icon = R.drawable.material_schedule,
                label = stringResource(R.string.decide_later),
                tint = AppTheme.colors.later,
                onIcon = AppTheme.colors.onLater,
                active = (-verticalProgress).coerceAtLeast(0f),
                enabled = enabled,
                onClick = { decide("LATER") },
            )
        }
        if (!horizontalOnly && "WATCHED" != exclude) {
            JoystickButton(
                modifier = Modifier.offset(y = dy),
                size = button,
                iconSize = icon,
                icon = R.drawable.decision_eye,
                label = stringResource(R.string.watched),
                tint = AppTheme.colors.watched,
                onIcon = AppTheme.colors.onWatched,
                active = verticalProgress.coerceAtLeast(0f),
                enabled = enabled,
                onClick = { decide("WATCHED") },
            )
        }
        if ("WONT_WATCH" != exclude) {
            JoystickButton(
                modifier = Modifier.offset(x = -dx),
                size = button,
                iconSize = icon,
                icon = R.drawable.decision_cross,
                label = stringResource(R.string.wont_watch),
                tint = AppTheme.colors.wontWatch,
                onIcon = AppTheme.colors.onWontWatch,
                active = (-progress).coerceAtLeast(0f),
                enabled = enabled,
                onClick = { decide("WONT_WATCH") },
            )
        }
        if ("WILL_WATCH" != exclude) {
            JoystickButton(
                modifier = Modifier.offset(x = dx),
                size = button,
                iconSize = icon,
                icon = R.drawable.decision_heart,
                label = stringResource(R.string.will_watch),
                tint = AppTheme.colors.willWatch,
                onIcon = AppTheme.colors.onWillWatch,
                active = progress.coerceAtLeast(0f),
                enabled = enabled,
                onClick = { decide("WILL_WATCH") },
            )
        }
    }
}

@Composable
private fun JoystickButton(
    modifier: Modifier,
    size: Dp,
    iconSize: Dp,
    icon: Int,
    label: String,
    tint: Color,
    onIcon: Color,
    active: Float,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val pulse = (active * 2.5f).coerceAtMost(1f)
    Box(modifier, contentAlignment = Alignment.Center) {
        // Внешнее кольцо растёт и ярчает при движении карточки в эту сторону.
        Box(
            Modifier.size(size + 22.dp * pulse)
                .background(tint.copy(alpha = .18f + .27f * pulse), CircleShape),
        )
        Box(
            Modifier.size(size)
                .graphicsLayer {
                    val s = 1f + .14f * pulse
                    scaleX = s
                    scaleY = s
                }
                .background(tint, CircleShape)
                .clickable(
                    enabled = enabled,
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(icon),
                label,
                modifier = Modifier.size(iconSize),
                colorFilter = ColorFilter.tint(onIcon),
            )
        }
    }
}
