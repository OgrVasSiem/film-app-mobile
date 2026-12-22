package com.example.film_app_mobile.feature.premium.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.premium.state.*

@Composable
internal fun Benefits() {
    Benefit(
        R.drawable.sheet_shield_off,
        AppTheme.colors.gold,
        R.string.benefit_ads,
        R.string.benefit_ads_detail,
    )
    Benefit(
        R.drawable.sheet_clapperboard,
        AppTheme.colors.accent,
        R.string.benefit_daily,
        R.string.benefit_daily_detail,
    )
    Benefit(
        R.drawable.sheet_layers,
        AppTheme.colors.swipeLike,
        R.string.benefit_packs,
        R.string.benefit_packs_detail,
    )
    Benefit(
        R.drawable.decision_heart,
        AppTheme.colors.holidayBadge,
        R.string.joint_benefit,
        R.string.joint_benefit_detail,
    )
}

@Composable
private fun Benefit(icon: Int, color: Color, title: Int, detail: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
            painterResource(icon),
            null,
            Modifier.size(40.dp).background(color, RoundedCornerShape(12.dp)).padding(10.dp),
            tint = AppTheme.colors.onGold,
        )
        Column {
            AppText(stringResource(title), style = AppTheme.typography.button)
            AppText(stringResource(detail), color = AppTheme.colors.textSecondary)
        }
    }
}
