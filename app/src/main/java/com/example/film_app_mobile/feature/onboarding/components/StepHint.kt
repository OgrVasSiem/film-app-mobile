package com.example.film_app_mobile.feature.onboarding.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.onboarding.state.SwipeHint

@Composable
internal fun StepHint(
    step: Int,
    wrong: Boolean,
    modifier: Modifier = Modifier,
    onPerform: (() -> Unit)? = null,
) {
    val hint = SwipeHint.entries[step]
    val tint = when (hint) {
        SwipeHint.Right -> AppTheme.colors.swipeLike
        SwipeHint.Left -> AppTheme.colors.swipeDislike
        SwipeHint.Down -> AppTheme.colors.accent
        SwipeHint.Up -> AppTheme.colors.later
    }
    val pulse by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900)),
        label = "pulse",
    )
    val background by animateColorAsState(
        targetValue = if (wrong) {
            lerp(AppTheme.colors.surface, AppTheme.colors.swipeDislike, .28f)
        } else AppTheme.colors.surface,
        label = "stepHint",
    )
    val shape = RoundedCornerShape(20.dp)
    val title = AppTheme.typography.button.copy(fontSize = 18.sp, lineHeight = 23.sp)
    val body = AppTheme.typography.body.copy(fontSize = 16.sp, lineHeight = 21.sp)
    val action = stringResource(hint.title)
    Column(
        modifier.fillMaxWidth()
            .clip(shape)
            .background(background)
            .then(if (wrong) Modifier.border(2.dp, AppTheme.colors.swipeDislike, shape) else Modifier)
            .then(
                if (onPerform == null) Modifier
                else Modifier.clickable(role = Role.Button, onClickLabel = action, onClick = onPerform)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(44.dp).background(tint.copy(alpha = .16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(hint.icon), null, Modifier.size(22.dp), tint = tint)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StableHintLine(step) {
                    SwipeHint.entries.forEach {
                        AppText(stringResource(it.title), style = title)
                    }
                }
                StableHintLine(if (wrong) SwipeHint.entries.size else step) {
                    SwipeHint.entries.forEach {
                        AppText(
                            stringResource(it.text),
                            style = body,
                            color = AppTheme.colors.textPrimary.copy(alpha = .8f),
                        )
                    }
                    AppText(
                        stringResource(R.string.onboarding_wrong),
                        style = body,
                        color = AppTheme.colors.textPrimary,
                    )
                }
            }
            Icon(
                painterResource(R.drawable.material_arrow_forward),
                null,
                Modifier.size(26.dp)
                    .rotate(hint.rotation)
                    .offset { androidx.compose.ui.unit.IntOffset((pulse * 8.dp.toPx()).toInt(), 0) },
                tint = tint,
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            repeat(SwipeHint.entries.size) { index ->
                Box(
                    Modifier.size(8.dp).background(
                        if (index <= step) tint else AppTheme.colors.border,
                        CircleShape,
                    )
                )
            }
        }
    }
}

// Измеряем все варианты при текущей ширине и масштабе шрифта, размещаем только активный.
@Composable
private fun StableHintLine(selected: Int, content: @Composable () -> Unit) {
    Layout(content = content) { items, constraints ->
        val options = items.map { it.measure(constraints) }
        layout(options.maxOf { it.width }, options.maxOf { it.height }) {
            options[selected].placeRelative(0, 0)
        }
    }
}
