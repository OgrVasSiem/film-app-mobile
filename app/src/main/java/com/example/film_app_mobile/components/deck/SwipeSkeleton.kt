package com.example.film_app_mobile.components.deck

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.DecisionControls

@Composable
internal fun ColumnScope.SwipeSkeleton(horizontalOnly: Boolean = false) {
    Box(Modifier.fillMaxWidth().weight(1f).testTag("swipe-skeleton")) {
        ContentSlot(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp))
    }
    DecisionControls(
        enabled = false,
        large = true,
        horizontalOnly = horizontalOnly,
        loading = true,
        decide = {},
    )
}
