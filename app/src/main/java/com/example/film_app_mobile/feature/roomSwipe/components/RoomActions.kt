package com.example.film_app_mobile.feature.roomSwipe.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun RoomActions(
    count: Int?,
    busy: Boolean,
    matches: () -> Unit,
    close: () -> Unit,
) {
    if (count != null) {
        Row(
            modifier = Modifier
                .sizeIn(
                    minWidth = 48.dp,
                    minHeight = 48.dp
                )
                .clickable(
                    enabled = !busy,
                    onClick = matches
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.decision_heart),
                contentDescription = stringResource(R.string.joint_matches),
                modifier = Modifier.size(20.dp),
                tint = AppTheme.colors.holidayBadge,
            )

            AppText(
                text = count.toString(),
                style = AppTheme.typography.button
            )
        }
    }
    IconButton(
        enabled = !busy,
        onClick = close
    ) {
        Icon(
            painter = painterResource(R.drawable.sheet_x),
            contentDescription = stringResource(R.string.joint_close),
            tint = AppTheme.colors.textSecondary,
        )
    }
}
