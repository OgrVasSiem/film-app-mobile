package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun RequestFeedback(
    status: RequestStatus,
    retry: () -> Unit,
    hasContent: Boolean = false,
    recover: (() -> Unit)? = null,
    hasTopBar: Boolean = true,
    content: @Composable () -> Unit,
) {
    val holder = rememberSaveableStateHolder()
    val networkError = status as? RequestStatus.Error
    val disconnected = networkError?.message == R.string.connection_error || status == RequestStatus.RetryingConnection
    if (status is RequestStatus.Error && !hasContent && !disconnected) {
        Column(
            Modifier.fillMaxSize()
                .background(AppTheme.colors.background)
                .safeDrawingPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppText(status.text ?: stringResource(status.message), textAlign = TextAlign.Center)
            Action(stringResource(R.string.retry), action = retry)
            recover?.let { Link(stringResource(R.string.back_to_form), true, it) }
        }
    } else {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { holder.SaveableStateProvider("content", content) }
                if (status is RequestStatus.Error && !disconnected) {
                    AppText(
                        status.text ?: stringResource(status.message),
                        Modifier.align(Alignment.CenterHorizontally),
                    )
                    Link(stringResource(R.string.retry), true, retry)
                }
            }
            ConnectionBadge(
                visible = disconnected && !LocalOffline.current,
                retry = retry.takeIf { networkError?.autoRetry == true },
                hasTopBar = hasTopBar,
            )
        }
    }
}
