package com.example.film_app_mobile.feature.roomSetup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType

@Composable
internal fun RoomContentTabs(type: ContentType, enabled: Boolean, selectType: (ContentType) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(AppTheme.colors.roomMuted, CircleShape).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ContentType.entries.forEach { item ->
            val selected = item == type
            val color = if (selected) AppTheme.colors.roomOnPrimary else AppTheme.colors.textSecondary
            Row(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (selected) AppTheme.colors.accent else AppTheme.colors.transparent)
                    .selectable(selected, enabled = enabled, role = Role.Tab) { selectType(item) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Icon(painterResource(item.icon), null, Modifier.size(18.dp), color)
                AppText(stringResource(item.value), style = RoomText.action, color = color)
            }
        }
    }
}
