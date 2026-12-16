package com.example.film_app_mobile.feature.joint.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.network.dto.JointCatalogDto

@Composable
internal fun JointNote(text: String, color: Color = AppTheme.colors.textSecondary) {
    AppText(
        text, Modifier.fillMaxWidth(),
        style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
        color = color, textAlign = TextAlign.Center,
    )
}

@Composable
internal fun JointQuota(catalog: JointCatalogDto?) {
    if (catalog == null) return
    val remaining = catalog.sessionsRemaining
    if (catalog.unlimited) {
        JointNote(stringResource(R.string.joint_unlimited), AppTheme.colors.gold)
    } else if (remaining != null) {
        JointNote(stringResource(R.string.joint_remaining, remaining))
    }
}
