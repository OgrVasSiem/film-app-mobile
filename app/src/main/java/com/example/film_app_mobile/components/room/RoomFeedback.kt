package com.example.film_app_mobile.components.room

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun RoomFeedback(busy: Boolean, error: Int?) {
    if (busy) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), color = AppTheme.colors.accent)
        }
    }
    error?.let { JointNote(stringResource(it), AppTheme.colors.swipeDislike) }
}
