package com.example.film_app_mobile.components.dialogs

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.room.RoomFeedback
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun CloseRoomDialog(
    busy: Boolean,
    error: Int?,
    dismiss: () -> Unit,
    close: () -> Unit,
) {
    AppAlertDialog(
        title = stringResource(R.string.joint_close_title),
        text = stringResource(R.string.joint_close_note),
        dismiss = dismiss,
        showDefaultAction = false,
    ) {
        RoomFeedback(busy, error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JointButton(
                R.string.joint_cancel,
                Modifier.weight(1f),
                enabled = !busy,
                secondary = true,
                click = dismiss,
            )
            JointButton(
                R.string.joint_close,
                Modifier.weight(1.4f),
                enabled = !busy,
                background = AppTheme.colors.wontWatch,
                foreground = AppTheme.colors.onWontWatch,
                click = close,
            )
        }
    }
}
