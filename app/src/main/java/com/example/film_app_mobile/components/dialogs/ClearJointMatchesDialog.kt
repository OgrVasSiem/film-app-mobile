package com.example.film_app_mobile.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.room.RoomFeedback
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun ClearJointMatchesDialog(
    type: ContentType,
    request: RequestStatus,
    dismiss: () -> Unit,
    confirm: () -> Unit,
) {
    AppAlertDialog(
        title = stringResource(R.string.joint_clear_title),
        text = stringResource(
            when (type) {
                ContentType.FILM -> R.string.joint_clear_films
                ContentType.SERIES -> R.string.joint_clear_series
            }
        ),
        icon = R.drawable.profile_trash,
        iconTint = AppTheme.colors.swipeDislike,
        dismiss = { if (!request.busy) dismiss() },
        showDefaultAction = false,
    ) {
        RoomFeedback(request.busy, request.error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JointButton(
                label = R.string.cancel,
                modifier = Modifier.weight(1f),
                enabled = !request.busy,
                secondary = true,
                click = dismiss,
            )
            JointButton(
                label = if (request.error == null) R.string.joint_clear_confirm else R.string.retry,
                modifier = Modifier.weight(1.2f),
                enabled = !request.busy,
                background = AppTheme.colors.wontWatch,
                foreground = AppTheme.colors.onWontWatch,
                click = confirm,
            )
        }
    }
}
