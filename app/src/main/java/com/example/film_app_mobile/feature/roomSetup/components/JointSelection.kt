package com.example.film_app_mobile.feature.roomSetup.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.components.room.roomGradient
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointPack
import com.example.film_app_mobile.feature.roomSetup.state.RoomSetupState
import com.example.film_app_mobile.feature.roomSetup.state.genre

@Composable
internal fun JointSelection(
    state: RoomSetupState,
    select: (JointPack?) -> Unit,
    refresh: () -> Unit,
) {
    if (state.catalog?.packs.isNullOrEmpty()) {
        if (!state.busy && state.error == null) {
            JointNote(stringResource(R.string.joint_empty))
            JointButton(R.string.retry, secondary = true, click = refresh)
        }
    } else {
        GeneralMix(state.selected == null, !state.busy) { select(null) }
        val selected = state.catalog.packs.firstOrNull { it.id == state.selected }
        if (state.genres.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectionHeader(R.string.joint_exclusive, selected)
                state.genres.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { option ->
                            GenreCard(
                                option = option,
                                selected = option.pack.id == state.selected,
                                enabled = !state.busy,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                select = select,
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (state.editorial.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.genres.isEmpty()) {
                    SelectionHeader(R.string.joint_editorial, selected)
                } else {
                    AppText(stringResource(R.string.joint_editorial), style = RoomText.heading)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.editorial, key = { it.id }) { pack ->
                        EditorialCard(pack, pack.id == state.selected, !state.busy, select)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionHeader(title: Int, selected: JointPack?) {
    val name = selected?.title ?: stringResource(R.string.joint_mix)
    val description = when {
        selected == null -> stringResource(R.string.joint_mix_summary)
        !selected.description.isNullOrBlank() -> selected.description
        else -> selected.genre()?.summary?.let { stringResource(it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppText(stringResource(title), style = RoomText.heading)
        AppText(
            text = if (description.isNullOrBlank()) name else stringResource(R.string.joint_summary, name, description),
            style = RoomText.description,
            color = AppTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GeneralMix(selected: Boolean, enabled: Boolean, select: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp).clip(shape)
            .background(roomGradient())
            .then(if (selected) Modifier.border(2.dp, AppTheme.colors.accent, shape) else Modifier)
            .selectable(selected, enabled, role = Role.RadioButton, onClick = select)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (selected) {
                    DeckCheck()
                } else {
                    Spacer(Modifier.size(20.dp).border(2.dp, AppTheme.colors.accent.copy(alpha = 0.5f), CircleShape))
                }
                AppText(stringResource(R.string.joint_mix), style = RoomText.heading)
            }
            AppText(
                stringResource(R.string.joint_mix_note),
                modifier = Modifier.padding(start = 28.dp),
                style = RoomText.description,
                color = AppTheme.colors.textSecondary,
            )
        }
        Image(painterResource(R.drawable.room_mix), null, Modifier.size(96.dp, 80.dp))
    }
}
