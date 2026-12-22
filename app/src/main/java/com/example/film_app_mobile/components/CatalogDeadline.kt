package com.example.film_app_mobile.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.film_app_mobile.core.models.CatalogSection
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.delay

internal fun CatalogSection.refreshDeadline(): String? =
    nextRefreshAt.takeUnless { key == "EDITORIAL" || key == "FOR_YOU" }

internal fun parseDeadline(value: String?): Instant? = value?.let { Instant.parseOrNull(it) }

@Composable
internal fun CatalogDeadline(
    deadline: String?,
    reload: suspend () -> Unit,
) {
    val latestReload by rememberUpdatedState(reload)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, deadline) {
        val end = parseDeadline(deadline) ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(((end - Clock.System.now()).inWholeMilliseconds.coerceAtLeast(0) + 250).milliseconds)
            latestReload()
        }
    }
}
