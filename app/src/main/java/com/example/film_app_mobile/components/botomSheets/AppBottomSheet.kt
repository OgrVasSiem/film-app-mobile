package com.example.film_app_mobile.components.botomSheets

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@SuppressLint("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppBottomSheet(
    dismiss: () -> Unit,
    title: String? = null,
    subtitle: String? = null,
    badge: String? = null,
    visible: Boolean = true,
    skipPartiallyExpanded: Boolean = true,
    dismissEnabled: Boolean = true,
    gesturesEnabled: Boolean = true,
    showDragHandle: Boolean = true,
    showCloseButton: Boolean = true,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!visible) return

    val latestDismissEnabled by rememberUpdatedState(dismissEnabled)

    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = skipPartiallyExpanded,
        confirmValueChange = { value ->
            value != SheetValue.Hidden || latestDismissEnabled
        },
    )

    ModalBottomSheet(
        onDismissRequest = {
            if (dismissEnabled) dismiss()
        },
        sheetState = sheet,
        sheetGesturesEnabled = gesturesEnabled,
        dragHandle = if (showDragHandle) {
            {
                Spacer(
                    Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .size(40.dp, 4.dp)
                        .background(
                            AppTheme.colors.textSecondary.copy(alpha = .4f),
                            CircleShape,
                        )
                )
            }
        } else null,
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
        ),
        containerColor = if (footer == null) {
            AppTheme.colors.sheet
        } else {
            AppTheme.colors.surface
        },
        contentColor = AppTheme.colors.textPrimary,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(
                    max = LocalConfiguration.current.screenHeightDp.dp * .86f
                )
        ) {
            Column {
                if (title != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppText(
                                    title,
                                    style = AppTheme.typography.title,
                                )

                                badge?.let {
                                    AppText(
                                        it,
                                        Modifier
                                            .background(
                                                AppTheme.colors.gold,
                                                CircleShape,
                                            )
                                            .padding(
                                                horizontal = 8.dp,
                                                vertical = 2.dp,
                                            ),
                                        style = AppTheme.typography.caption,
                                        color = AppTheme.colors.onGold,
                                    )
                                }
                            }

                            subtitle?.let {
                                AppText(
                                    it,
                                    color = AppTheme.colors.textSecondary,
                                )
                            }
                        }

                        if (showCloseButton && dismissEnabled) {
                            SheetCloseButton(dismiss)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )

                footer?.invoke()

                Spacer(Modifier.height(12.dp))
            }

            if (title == null && showCloseButton && dismissEnabled) {
                SheetCloseButton(
                    dismiss = dismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp),
                )
            }
        }
    }
}

@Composable
internal fun SheetCloseButton(dismiss: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = dismiss, modifier = modifier) {
        Icon(
            painterResource(R.drawable.sheet_x),
            stringResource(R.string.dismiss_sheet_icon),
            Modifier.size(36.dp)
                .background(AppTheme.colors.sheet, CircleShape)
                .border(1.dp, AppTheme.colors.border, CircleShape)
                .padding(9.dp),
            tint = AppTheme.colors.textPrimary,
        )
    }
}
