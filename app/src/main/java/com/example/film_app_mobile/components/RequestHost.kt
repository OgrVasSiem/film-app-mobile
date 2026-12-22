package com.example.film_app_mobile.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.film_app_mobile.R
import com.example.film_app_mobile.presentation.RequestStatus

// Only resumed destinations can own feedback. A disposed destination cannot clear its successor.
private class FeedbackHost {
    var source by mutableStateOf<RequestSource?>(null)
}

private class RequestSource(
    val status: RequestStatus,
    val retry: () -> Unit,
    val hasTopBar: Boolean,
)

private val LocalFeedback = staticCompositionLocalOf<FeedbackHost?> { null }

@Composable
internal fun TrackRequest(
    status: RequestStatus,
    retry: () -> Unit,
    hasTopBar: Boolean = true,
) {
    val host = LocalFeedback.current ?: return
    val latestRetry by rememberUpdatedState(retry)
    LifecycleResumeEffect(host, status, hasTopBar) {
        val source = RequestSource(status, { latestRetry() }, hasTopBar)
        host.source = source
        onPauseOrDispose {
            if (host.source === source) host.source = null
        }
    }
}

@Composable
internal fun RequestHost(
    offline: Boolean,
    restoring: Boolean,
    retrySession: () -> Unit,
    hasTopBar: Boolean,
    content: @Composable () -> Unit,
) {
    val host = remember { FeedbackHost() }
    CompositionLocalProvider(LocalFeedback provides host, LocalOffline provides offline) {
        Box(Modifier.fillMaxSize()) {
            content()
            RequestBanner(host, offline, restoring, retrySession, hasTopBar)
        }
    }
}

@Composable
private fun RequestBanner(
    host: FeedbackHost,
    offline: Boolean,
    restoring: Boolean,
    retrySession: () -> Unit,
    hasTopBar: Boolean,
) {
    val source = host.source
    val status = source?.status
    val error = status as? RequestStatus.Error
    val message = when {
        offline -> R.string.no_internet
        restoring || status == RequestStatus.RetryingConnection -> R.string.connection_error
        else -> error?.message
    }
    ConnectionBadge(
        visible = message != null,
        message = message ?: R.string.connection_error,
        text = error?.text?.takeUnless { offline || restoring },
        hasTopBar = source?.hasTopBar ?: hasTopBar,
        retry = when {
            offline -> null
            restoring -> retrySession
            error?.autoRetry == true && error.message in setOf(R.string.connection_error, R.string.server_error) ->
                source?.retry
            else -> null
        },
        manualRetry = source?.retry?.takeIf { !offline && !restoring && error != null },
    )
}
