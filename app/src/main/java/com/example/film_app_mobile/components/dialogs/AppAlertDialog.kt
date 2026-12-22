package com.example.film_app_mobile.components.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun AppAlertDialog(
    title: String,
    text: String? = null,
    icon: Int? = null,
    iconTint: Color? = null,
    dismiss: () -> Unit,
    visible: Boolean = true,
    showDefaultAction: Boolean = true,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    AppDialog(visible = visible, dismiss = dismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AppTheme.colors.sheet)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                val tint = iconTint ?: AppTheme.colors.accent
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(tint.copy(alpha = .16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = tint,
                    )
                }
            }

            AppText(
                title,
                style = AppTheme.typography.title,
                textAlign = TextAlign.Center,
            )

            text?.let {
                AppText(
                    it,
                    color = AppTheme.colors.textPrimary.copy(alpha = .76f),
                    textAlign = TextAlign.Center,
                )
            }

            content()

            if (showDefaultAction) Action(
                label = stringResource(R.string.dialog_ok),
                enabled = true,
                action = dismiss
            )
        }
    }
}
