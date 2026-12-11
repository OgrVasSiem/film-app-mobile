package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun AppMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val offset = with(LocalDensity.current) { 6.dp.roundToPx() }
    Popup(
        alignment = Alignment.BottomStart,
        offset = IntOffset(0, offset),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier.widthIn(min = 200.dp, max = 260.dp)
                .clip(shape)
                .background(AppTheme.colors.sheet)
                .border(1.dp, AppTheme.colors.border, shape)
                .padding(vertical = 6.dp),
            content = content,
        )
    }
}

@Composable
internal fun AppMenuItem(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppText(
            label,
            Modifier.weight(1f),
            color = if (selected) AppTheme.colors.accent else AppTheme.colors.textPrimary,
        )
        if (selected)
            Icon(
                painterResource(R.drawable.material_check_circle),
                null,
                Modifier.size(18.dp),
                tint = AppTheme.colors.accent,
            )
    }
}
