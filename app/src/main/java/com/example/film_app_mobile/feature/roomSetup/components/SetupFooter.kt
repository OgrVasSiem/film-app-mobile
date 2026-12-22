package com.example.film_app_mobile.feature.roomSetup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.room.RoomAction
import com.example.film_app_mobile.components.room.RoomText
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomSetup.state.RoomMode
import com.example.film_app_mobile.feature.roomSetup.state.RoomSetupState

@Composable
internal fun SetupFooter(state: RoomSetupState, create: () -> Unit) {
    val local = state.draft.mode == RoomMode.LOCAL
    Column {
        Spacer(
            Modifier.fillMaxWidth().height(24.dp).background(
                Brush.verticalGradient(listOf(AppTheme.colors.background.copy(alpha = 0f), AppTheme.colors.background)),
            ),
        )
        Column(
            modifier = Modifier.fillMaxWidth().background(AppTheme.colors.background)
                .navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.catalog == null) {
                ContentSlot(Modifier.fillMaxWidth().height(56.dp))
                ContentSlot(Modifier.width(220.dp).height(16.dp))
            } else {
                RoomAction(
                    label = if (local) R.string.joint_local_start else R.string.joint_create,
                    enabled = state.canCreate && !state.busy,
                    onClick = create,
                )
                if (!state.catalog.unlimited && !local) {
                    AppText(
                        text = stringResource(R.string.joint_round_charge),
                        style = RoomText.caption,
                        color = AppTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SetupSkeleton() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { ContentSlot(Modifier.weight(1f).height(76.dp)) }
    }
    ContentSlot(Modifier.fillMaxWidth().height(56.dp))
    ContentSlot(Modifier.fillMaxWidth().height(112.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ContentSlot(Modifier.width(204.dp).height(24.dp))
        ContentSlot(Modifier.fillMaxWidth().height(18.dp))
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { ContentSlot(Modifier.weight(1f).height(96.dp)) }
            }
        }
    }
}
