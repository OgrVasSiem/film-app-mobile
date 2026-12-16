package com.example.film_app_mobile.feature.joint.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.ContentTypeSwitch
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.network.dto.JointPackDto
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.feature.joint.state.JointState

@Composable
internal fun JointSelection(state: JointState, vm: JointViewModel) {
    val catalog = state.catalog
    AppText(stringResource(R.string.joint_what), style = AppTheme.typography.title)
    ContentTypeSwitch(state.type) { if (!state.busy) vm.selectType(it) }
    JointQuota(catalog)
    if (catalog == null || catalog.packs.isEmpty()) {
        if (!state.busy && state.error == null) {
            JointNote(stringResource(R.string.joint_empty))
            JointButton(R.string.retry, secondary = true) { vm.refresh() }
        }
    } else {
        AppText(stringResource(R.string.joint_choose), style = AppTheme.typography.cardTitle)
        PackOption(null, state.selected == null) { if (!state.busy) vm.select(null) }
        for (exclusive in listOf(true, false)) {
            val packs = catalog.packs.filter { it.jointOnly == exclusive }
            if (packs.isNotEmpty()) {
                AppText(
                    stringResource(if (exclusive) R.string.joint_exclusive else R.string.joint_editorial),
                    style = AppTheme.typography.cardTitle,
                )
                packs.forEach { pack ->
                    PackOption(pack, state.selected == pack.id) { if (!state.busy) vm.select(pack) }
                }
            }
        }
    }
}

@Composable
private fun PackOption(pack: JointPackDto?, selected: Boolean, click: () -> Unit) {
    val color = when {
        selected -> AppTheme.colors.accent
        pack?.premium == true -> AppTheme.colors.gold
        else -> AppTheme.colors.border
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(AppTheme.colors.textField)
            .border(if (selected) 2.dp else 1.dp, color, shape)
            .clickable(role = Role.RadioButton, onClick = click).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (pack == null) {
            Icon(painterResource(R.drawable.sheet_layers), null, Modifier.size(48.dp), tint = AppTheme.colors.accent)
        } else Poster(pack.coverUrl, Modifier.size(62.dp, 52.dp).clip(RoundedCornerShape(10.dp)), ContentScale.Crop)
        Column(Modifier.weight(1f)) {
            AppText(pack?.title ?: stringResource(R.string.joint_mix), style = AppTheme.typography.button)
            val note = if (pack == null) stringResource(R.string.joint_mix_note) else pack.description
            if (!note.isNullOrBlank()) AppText(note, style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary, maxLines = 2)
        }
        if (pack?.premium == true) Icon(painterResource(R.drawable.sheet_crown),
            stringResource(R.string.joint_premium), Modifier.size(20.dp), tint = AppTheme.colors.gold)
        if (selected) Icon(painterResource(R.drawable.material_check_circle), null,
            Modifier.size(24.dp), tint = AppTheme.colors.accent)
    }
}
