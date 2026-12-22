package com.example.film_app_mobile.feature.premium.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.premium.state.*

@Composable
internal fun PurchaseFooter(
    enabled: Boolean,
    buy: () -> Unit,
    notice: Int?,
    openDocument: (Int) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
