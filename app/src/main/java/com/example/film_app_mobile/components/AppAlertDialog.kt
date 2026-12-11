package com.example.film_app_mobile.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun AppAlertDialog(
    title: String,
    text: String? = null,
    icon: Int? = null,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    dismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Dialog(onDismissRequest = dismiss) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AppTheme.colors.sheet)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                val tint = iconTint ?: AppTheme.colors.accent
                Box(
                    Modifier.size(48.dp).background(tint.copy(alpha = .16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(icon),
                        null,
                        Modifier.size(24.dp),
                        tint = tint,
                    )
                }
            }
            AppText(
                title,
                style = AppTheme.typography.title,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            text?.let {
                AppText(
                    it,
                    color = AppTheme.colors.textPrimary.copy(alpha = .76f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            content()
            Action(stringResource(R.string.dialog_ok), true, dismiss)
        }
    }
}
