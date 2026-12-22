package com.example.film_app_mobile.feature.avatar.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AccountAvatar
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Avatar

@Composable
internal fun DinosaurGrid(
    choices: List<Avatar>?,
    current: String?,
    enabled: Boolean,
    select: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val count = choices?.size ?: 6
        repeat((count + 2) / 3) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(3) { column ->
                    val index = row * 3 + column
                    val choice = choices?.getOrNull(index)
                    val tile = Modifier.weight(1f).aspectRatio(1f)
                    when {
                        choices == null -> ContentSlot(tile.clip(CircleShape))
                        choice == null -> Spacer(tile)
                        else -> {
                            val selected = current == choice.avatarId
                            val description = stringResource(R.string.avatar_choice, index + 1)
                            val color = if (selected) AppTheme.colors.accent else AppTheme.colors.border
                            AccountAvatar(
                                choice.avatarUrl,
                                tile.border(if (selected) 3.dp else 1.dp, color, CircleShape)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = description }
                                    .selectable(selected, enabled && !selected, role = Role.RadioButton) {
                                        select(choice.avatarId)
                                    }
                                    .padding(5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
