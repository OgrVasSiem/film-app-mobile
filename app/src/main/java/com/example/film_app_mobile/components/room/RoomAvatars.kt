package com.example.film_app_mobile.components.room

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.components.AccountAvatar
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointPartner

@Composable
internal fun RoomAvatars(people: List<JointPartner>) {
    if (people.isEmpty()) return
    Row(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy((-12).dp)) {
        people.take(3).forEach { player ->
            AccountAvatar(
                player.avatarUrl,
                Modifier.size(32.dp)
                    .border(1.dp, AppTheme.colors.surface, CircleShape)
                    .semantics { contentDescription = player.login },
            )
        }
    }
}
