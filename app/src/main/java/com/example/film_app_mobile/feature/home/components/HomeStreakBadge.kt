package com.example.film_app_mobile.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun HomeStreakBadge(
    days: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .height(40.dp)
                .clip(RoundedCornerShape(50.dp))
                .background(AppTheme.colors.streakBackground)
                .border(1.dp, AppTheme.colors.gold.copy(alpha = .25f), RoundedCornerShape(50.dp))
                .then(
                    if (onClick != null)
                        Modifier.clickable(
                            role = androidx.compose.ui.semantics.Role.Button,
                            onClick = onClick,
                        )
                    else Modifier
                )
                .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_fire_streak),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = AppTheme.colors.gold,
        )

        AppText(
            text = days.toString(),
            style = AppTheme.typography.cardTitle,
            color = AppTheme.colors.gold,
        )
    }
}
