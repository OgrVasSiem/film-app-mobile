package com.example.film_app_mobile.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import kotlinx.coroutines.delay

internal val LocalOffline = compositionLocalOf { false }

@Composable
internal fun ConnectionBadge(
    visible: Boolean,
    retry: (() -> Unit)? = null,
    message: Int = R.string.connection_error,
    text: String? = null,
    manualRetry: (() -> Unit)? = null,
    hasTopBar: Boolean = true,
) {
    val latest by rememberUpdatedState(retry)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(visible, retry != null, lifecycle) {
        if (visible && latest != null) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(5000L)
                latest?.invoke()
            }
        }
    }
    Box(
        Modifier.fillMaxWidth().statusBarsPadding()
            .padding(top = if (hasTopBar) 64.dp else 0.dp)
            .clipToBounds(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(AppTheme.colors.connectionBadge, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppText(
                    text ?: stringResource(message),
                    Modifier.weight(1f, fill = false),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.onConnectionBadge,
                )
                if (manualRetry != null) {
                    AppText(
                        stringResource(R.string.retry),
                        Modifier.clickable(role = Role.Button, onClick = manualRetry)
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        style = AppTheme.typography.button,
                        color = AppTheme.colors.onConnectionBadge,
                    )
                }
            }
        }
    }
}
