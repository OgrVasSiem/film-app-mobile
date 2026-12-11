package com.example.film_app_mobile.components

import androidx.compose.runtime.*
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

internal fun parseDeadline(value: String?): Instant? = value?.let { Instant.parseOrNull(it) }

@Composable
internal fun CatalogDeadline(deadline: String?, busy: () -> Boolean, reload: () -> Unit) {
    val latestBusy by rememberUpdatedState(busy)
    val latestReload by rememberUpdatedState(reload)
    LaunchedEffect(deadline) {
        val end = parseDeadline(deadline) ?: return@LaunchedEffect
        delay((end - Clock.System.now()).inWholeMilliseconds.coerceAtLeast(0))
        snapshotFlow { latestBusy() }.first { !it }
        latestReload()
    }
}
