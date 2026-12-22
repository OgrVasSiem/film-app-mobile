package com.example.film_app_mobile.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun FilmRowSkeleton() {
    Row(
        Modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ContentSlot(Modifier.fillMaxWidth(.33f).fillMaxHeight())
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ContentSlot(Modifier.height(26.dp))
            ContentSlot(Modifier.fillMaxWidth(.65f).height(14.dp))
            ContentSlot(Modifier.height(32.dp))
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { ContentSlot(Modifier.size(40.dp)) }
            }
        }
    }
}
