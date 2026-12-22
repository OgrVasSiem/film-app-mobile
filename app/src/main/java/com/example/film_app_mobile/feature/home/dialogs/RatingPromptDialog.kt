package com.example.film_app_mobile.feature.home.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.dialogs.AppDialog
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun RatingPromptDialog(
    onRate: () -> Unit,
    onLater: () -> Unit
) {
    AppDialog(visible = true, dismiss = onLater) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AppTheme.colors.sheet)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(AppTheme.colors.accent.copy(alpha = .16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.profile_star),
                    null,
                    Modifier.size(24.dp),
                    tint = AppTheme.colors.accent,
                )
            }
            AppText(
                stringResource(R.string.rating_title),
                style = AppTheme.typography.title,
                textAlign = TextAlign.Center,
            )
            AppText(
                stringResource(R.string.rating_text),
                color = AppTheme.colors.textPrimary.copy(alpha = .76f),
                textAlign = TextAlign.Center,
            )
            Action(stringResource(R.string.rating_accept), true, onRate)
            AppText(
                stringResource(R.string.rating_later),
                Modifier
                    .clickable(role = Role.Button, onClick = onLater)
                    .padding(8.dp),
                style = AppTheme.typography.button,
                color = AppTheme.colors.textSecondary,
            )
        }
    }
}
