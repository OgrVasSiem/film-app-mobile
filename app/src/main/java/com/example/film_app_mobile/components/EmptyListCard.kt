package com.example.film_app_mobile.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
internal fun EmptyListCard(hint: String? = null) {
    Column(
        Modifier.fillMaxWidth()
            .background(AppTheme.colors.surface, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_library),
            null,
            Modifier.size(24.dp),
            tint = AppTheme.colors.accent,
        )
        AppText(stringResource(R.string.empty_list), style = AppTheme.typography.button)
        if (hint != null)
            AppText(
                hint,
                style = AppTheme.typography.caption,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
    }
}
