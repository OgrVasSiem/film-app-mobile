package com.example.film_app_mobile.feature.premium.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.premium.state.PremiumTerm

@Composable
internal fun TermSelector(selected: PremiumTerm, prices: Map<PremiumTerm, String>, loading: Boolean, enabled: Boolean, select: (PremiumTerm) -> Unit) {
    Column(
        Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PremiumTerm.entries.forEach { term ->
            val active = selected == term
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier.fillMaxWidth()
                    .clip(shape)
                    .background(AppTheme.colors.sheet)
                    .border(
                        2.dp,
                        if (active) AppTheme.colors.gold else AppTheme.colors.border,
                        shape,
                    )
                    .selectable(active, enabled, Role.RadioButton) { select(term) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(20.dp)
                        .border(
                            2.dp,
                            if (active) AppTheme.colors.gold else AppTheme.colors.textSecondary,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (active)
                        Spacer(Modifier.size(10.dp).background(AppTheme.colors.gold, CircleShape))
                }
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppText(stringResource(term.label), style = AppTheme.typography.button)
                        if (term == PremiumTerm.QUARTER)
                            AppText(
                                stringResource(R.string.premium_hit),
                                Modifier.background(AppTheme.colors.gold, CircleShape)
                                    .padding(horizontal = 8.dp),
                                color = AppTheme.colors.onGold,
                                style = AppTheme.typography.caption,
                            )
                    }
                }
                val price = prices[term]
                if (price == null && loading) {
                    com.example.film_app_mobile.components.ContentSlot(Modifier.size(60.dp, 20.dp))
                } else {
                    AppText(price ?: stringResource(R.string.price_missing), style = AppTheme.typography.button)
                }
                if (active)
                    Icon(
                        painterResource(R.drawable.sheet_check),
                        null,
                        Modifier.size(16.dp),
                        tint = AppTheme.colors.gold,
                    )
            }
        }
    }
}
