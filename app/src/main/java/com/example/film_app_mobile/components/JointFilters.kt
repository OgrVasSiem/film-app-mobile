package com.example.film_app_mobile.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointGroup

@Composable
internal fun JointFilters(
    groups: List<JointGroup>,
    selected: String?,
    choose: (String?) -> Unit,
    clear: (() -> Unit)? = null,
) {
    if (groups.isEmpty() && clear == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.weight(1f)) {
            if (groups.isNotEmpty()) GroupChoices(groups, selected, choose)
        }
        if (clear != null) {
            Box(
                modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = clear)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = stringResource(R.string.joint_clear_all),
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.swipeDislike,
                )
            }
        }
    }
}

@Composable
private fun GroupChoices(groups: List<JointGroup>, selected: String?, choose: (String?) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (listOf(null) + groups).forEach { group ->
            val active = group?.key == selected
            val name = when (group?.kind) {
                null -> stringResource(R.string.joint_everyone)
                "PAIR", "COMPANY" -> group.names.joinToString()
                "LOCAL" -> stringResource(R.string.joint_local_group, group.names.firstOrNull().orEmpty())
                "LEGACY" -> stringResource(R.string.joint_legacy)
                else -> stringResource(R.string.joint_unknown)
            }
            AppText(
                name,
                Modifier.background(if (active) AppTheme.colors.accent else AppTheme.colors.textField, RoundedCornerShape(16.dp))
                    .selectable(active) { choose(group?.key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                color = if (active) AppTheme.colors.onAccent else AppTheme.colors.textPrimary,
                style = AppTheme.typography.caption,
            )
        }
    }
}
