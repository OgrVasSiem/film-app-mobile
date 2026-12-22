package com.example.film_app_mobile.components.room

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointCatalog
import com.example.film_app_mobile.core.resources.russianQuantity

@Composable
internal fun RoomRounds(catalog: JointCatalog, compact: Boolean = false) {
    val label = when {
        catalog.unlimited -> stringResource(if (compact) R.string.joint_infinite else R.string.joint_unlimited)
        catalog.sessionsRemaining != null -> LocalContext.current.russianQuantity(
            if (compact) R.plurals.joint_rounds else R.plurals.joint_rounds_available,
            catalog.sessionsRemaining,
        )
        else -> return
    }
    Row(
        modifier = if (compact) {
            Modifier.background(AppTheme.colors.surface, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)
        } else Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painterResource(R.drawable.room_rounds),
            contentDescription = null,
            modifier = Modifier.size(if (compact) 15.dp else 16.dp),
            tint = AppTheme.colors.accent,
        )
        AppText(
            label,
            style = if (compact) RoomText.caption else RoomText.description,
            color = if (compact) AppTheme.colors.accent else AppTheme.colors.textSecondary,
        )
    }
}
