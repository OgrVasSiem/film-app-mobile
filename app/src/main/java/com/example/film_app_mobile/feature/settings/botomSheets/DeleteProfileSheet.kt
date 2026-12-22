package com.example.film_app_mobile.feature.settings.botomSheets

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.presentation.RequestStatus
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.components.botomSheets.AppBottomSheet
import com.example.film_app_mobile.feature.settings.components.DangerAction

@Composable
internal fun DeleteProfileSheet(request: RequestStatus, dismiss: () -> Unit, delete: () -> Unit) {
    val busy = request.busy
    AppBottomSheet(
        dismiss = dismiss,
        dismissEnabled = !busy,
        title = stringResource(R.string.delete_account),
        subtitle = stringResource(R.string.delete_warning),
    ) {
        request.error?.let { AppText(stringResource(it), color = AppTheme.colors.swipeDislike) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) { Link(stringResource(R.string.cancel), !busy, dismiss) }
            Box(Modifier.weight(1f)) {
                DangerAction(stringResource(R.string.delete_account), !busy, delete)
            }
        }
    }
}
