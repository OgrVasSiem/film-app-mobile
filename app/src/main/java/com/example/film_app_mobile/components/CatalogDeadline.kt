package com.example.film_app_mobile.components

import androidx.compose.runtime.*
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

internal fun parseDeadline(value: String?): Instant? = value?.let { Instant.parseOrNull(it) }

@Composable
internal fun CatalogDeadline(
    deadline: String?,
    retryStale: Boolean = false,
    reload: suspend () -> Unit,
) {
    val latestReload by rememberUpdatedState(reload)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, deadline, retryStale) {
        val end = parseDeadline(deadline) ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay((end - Clock.System.now()).inWholeMilliseconds.coerceAtLeast(0) + 250)
            latestReload()
            // If the server still reports this deadline (e.g. clock skew), reconcile again.
            // A new deadline or READY cancels this coroutine immediately.
            if (retryStale) {
                var interval = 5_000L
                while (true) {
                    delay(interval)
                    latestReload()
                    interval = (interval * 2).coerceAtMost(60_000L)
                }
            }
        }
    }
}
