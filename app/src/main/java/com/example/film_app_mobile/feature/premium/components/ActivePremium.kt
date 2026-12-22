package com.example.film_app_mobile.feature.premium.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.premium.state.*

@Composable
internal fun ActivePremium() {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        AppTheme.colors.gold,
                        AppTheme.colors.holidayBadge,
                        AppTheme.colors.monthBadge,
                    )
                )
            )
            .padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painterResource(R.drawable.sheet_crown),
            null,
            Modifier.size(72.dp)
                .background(AppTheme.colors.onGold.copy(alpha = .18f), CircleShape)
                .padding(16.dp),
            tint = AppTheme.colors.onGold,
        )
        AppText(
            stringResource(R.string.premium_active_big),
            style = AppTheme.typography.accountTitle,
            color = AppTheme.colors.onGold,
            textAlign = TextAlign.Center,
        )
        AppText(
            stringResource(R.string.premium_active_subtitle),
            style = AppTheme.typography.button,
            color = AppTheme.colors.onGold.copy(alpha = .9f),
            textAlign = TextAlign.Center,
        )
    }
}
