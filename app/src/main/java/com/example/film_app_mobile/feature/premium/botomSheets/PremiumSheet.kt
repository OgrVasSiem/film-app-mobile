package com.example.film_app_mobile.feature.premium.botomSheets

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.premium.components.TermSelector
import com.example.film_app_mobile.feature.premium.state.*

@Composable
internal fun PremiumSheet(
    state: PremiumState,
    dismiss: () -> Unit,
    buy: () -> Unit,
    select: (PremiumTerm) -> Unit,
    dailyCompleted: Boolean = false,
    openDocument: (Int) -> Unit,
) {
    if (state.active) {
        ActivePremiumSheet(dismiss)
        return
    }
    AppBottomSheet(
        dismiss = dismiss,
        title = stringResource(R.string.premium_sheet_title),
        subtitle = stringResource(if (dailyCompleted) R.string.daily_premium_offer else R.string.premium_subtitle),
        footer = { PurchaseFooter(!state.request.busy, buy, state.request.error ?: state.notice, openDocument) },
    ) {
        HorizontalDivider(color = AppTheme.colors.border)
        Benefits()
        AppText(stringResource(R.string.term_select), color = AppTheme.colors.textSecondary)
        TermSelector(state.term, state.prices, state.pricesLoading, !state.request.busy, select)
    }
}

@Composable
private fun ActivePremiumSheet(dismiss: () -> Unit) {
    AppBottomSheet(
        dismiss = dismiss,
        title = stringResource(R.string.premium_sheet_title),
        subtitle = stringResource(R.string.premium_thanks),
    ) {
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
        HorizontalDivider(color = AppTheme.colors.border)
        Benefits()
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Benefits() {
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
private fun PurchaseFooter(
    enabled: Boolean,
    buy: () -> Unit,
    notice: Int?,
    openDocument: (Int) -> Unit,
) {
    HorizontalDivider(color = AppTheme.colors.border)
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painterResource(R.drawable.sheet_chevrons_up),
            null,
            Modifier.size(16.dp),
            tint = AppTheme.colors.textSecondary,
        )
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.colors.accent)
                .clickable(enabled = enabled, role = Role.Button, onClick = buy)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                painterResource(R.drawable.sheet_crown),
                null,
                Modifier.size(18.dp),
                tint = AppTheme.colors.onAccent,
            )
            AppText(
                stringResource(R.string.buy_premium),
                style = AppTheme.typography.button,
                color = AppTheme.colors.onAccent,
            )
        }
        notice?.let { AppText(stringResource(it), style = AppTheme.typography.caption) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf(R.string.terms_title, R.string.privacy_title).forEachIndexed { index, title ->
                if (index > 0) AppText("·", color = AppTheme.colors.textSecondary)
                Box(
                    Modifier.clickable(role = Role.Button) { openDocument(title) }
                        .heightIn(min = 32.dp)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        stringResource(title),
                        style = AppTheme.typography.caption.copy(fontSize = 10.sp),
                        color = AppTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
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
