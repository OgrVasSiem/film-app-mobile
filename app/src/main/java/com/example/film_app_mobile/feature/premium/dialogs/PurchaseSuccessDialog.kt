package com.example.film_app_mobile.feature.premium.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.dialogs.AppAlertDialog
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun PurchaseSuccessDialog(visible: Boolean, dismiss: () -> Unit) {
    AppAlertDialog(
        visible = visible,
        title = stringResource(R.string.premium_success_title),
        text = stringResource(R.string.premium_success_body),
        icon = R.drawable.sheet_crown,
        iconTint = AppTheme.colors.gold,
        dismiss = dismiss,
    )
}
