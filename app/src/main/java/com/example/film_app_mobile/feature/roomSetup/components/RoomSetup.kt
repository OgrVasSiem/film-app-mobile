package com.example.film_app_mobile.feature.roomSetup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomSetup.state.RoomDraft
import com.example.film_app_mobile.feature.roomSetup.state.RoomMode

@Composable
internal fun RoomSetup(
    draft: RoomDraft,
    enabled: Boolean,
    onMode: (RoomMode) -> Unit,
    onSize: (Int) -> Unit,
    onName: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RoomMode.entries.forEach { mode ->
                val active = mode == draft.mode
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 76.dp)
                        .clip(shape)
                        .background(if (active) AppTheme.colors.roomSelected else AppTheme.colors.surface)
                        .then(if (active) Modifier.border(2.dp, AppTheme.colors.accent, shape) else Modifier)
                        .selectable(active, enabled = enabled, role = Role.RadioButton) { onMode(mode) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        painterResource(mode.icon),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = if (active) AppTheme.colors.accent else AppTheme.colors.textSecondary,
                    )
                    AppText(
                        text = stringResource(mode.label),
                        style = RoomText.label,
                        color = if (active) AppTheme.colors.roomOnSelected else AppTheme.colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        if (draft.mode != RoomMode.SWIPES) {
            Column(
                Modifier.fillMaxWidth().background(AppTheme.colors.roomMuted, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (draft.mode) {
                    RoomMode.COMPANY -> PlayerCount(draft.size, enabled, onSize)
                    RoomMode.LOCAL -> GuestName(draft.name, enabled, onName)
                    RoomMode.SWIPES -> Unit
                }
            }
        }
    }
}

@Composable
private fun PlayerCount(size: Int, enabled: Boolean, onSize: (Int) -> Unit) {
    AppText(stringResource(R.string.joint_size), style = RoomText.label, color = AppTheme.colors.textSecondary)
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (number in 3..8) {
            val selected = number == size
            Box(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (selected) AppTheme.colors.accent else AppTheme.colors.surface)
                    .selectable(selected, enabled = enabled, role = Role.RadioButton) { onSize(number) },
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = number.toString(),
                    style = RoomText.label,
                    color = if (selected) AppTheme.colors.roomOnPrimary else AppTheme.colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun GuestName(name: String, enabled: Boolean, onName: (String) -> Unit) {
    val focus = LocalFocusManager.current
    val shape = RoundedCornerShape(12.dp)
    AppText(stringResource(R.string.joint_guest), style = RoomText.label)
    BasicTextField(
        value = name,
        onValueChange = onName,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        textStyle = RoomText.body.copy(color = AppTheme.colors.textPrimary),
        cursorBrush = SolidColor(AppTheme.colors.accent),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .background(AppTheme.colors.surface, shape).border(1.dp, AppTheme.colors.roomOutline, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        decorationBox = { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (name.isEmpty()) {
                    AppText(
                        stringResource(R.string.joint_guest_example),
                        style = RoomText.body,
                        color = AppTheme.colors.textSecondary,
                    )
                }
                field()
            }
        },
    )
    AppText(stringResource(R.string.joint_local_tip), style = RoomText.description, color = AppTheme.colors.textSecondary)
}
