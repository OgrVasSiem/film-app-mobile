package com.example.film_app_mobile.components.room

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun JointNotice(
    notice: Int?,
    error: Int?,
    busy: Boolean,
    refresh: () -> Unit,
) {
    notice?.let { JointNote(stringResource(it), AppTheme.colors.accent) }
    error?.let {
        JointNote(stringResource(it), AppTheme.colors.swipeDislike)
        JointButton(R.string.retry, enabled = !busy, click = refresh)
    }
}
