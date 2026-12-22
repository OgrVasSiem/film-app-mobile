package com.example.film_app_mobile.feature.roomSetup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.film_app_mobile.components.room.JointNotice
import com.example.film_app_mobile.components.room.JointRoundOffer
import com.example.film_app_mobile.components.room.RoomHeader
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.roomSetup.components.JointSelection
import com.example.film_app_mobile.feature.roomSetup.components.RoomContentTabs
import com.example.film_app_mobile.feature.roomSetup.components.RoomSetup
import com.example.film_app_mobile.feature.roomSetup.components.SetupFooter
import com.example.film_app_mobile.feature.roomSetup.components.SetupSkeleton
import com.example.film_app_mobile.feature.roomSetup.state.RoomSetupState
import com.example.film_app_mobile.presentation.room.RoomSession

@Composable
internal fun RoomSetupRoute(
    session: RoomSession,
    openPremium: () -> Unit,
    reward: (String) -> Unit,
    back: () -> Unit,
    viewModel: RoomSetupViewModel = viewModel { RoomSetupViewModel(session) },
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    RoomSetupScreen(
        state = state,
        vm = viewModel,
        openPremium = openPremium,
        reward = reward,
        back = back,
    )
}

@Composable
private fun RoomSetupScreen(
    state: RoomSetupState,
    vm: RoomSetupViewModel,
    openPremium: () -> Unit,
    reward: (String) -> Unit,
    back: () -> Unit,
) {
    val limited = state.catalog != null && !state.hasRounds
    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = AppTheme.colors.background,
        topBar = { RoomHeader(back = back, catalog = state.catalog) },
        bottomBar = { if (!limited) SetupFooter(state, vm::create) },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(
                top = padding.calculateTopPadding(),
                bottom = (padding.calculateBottomPadding() - if (limited) 0.dp else 24.dp).coerceAtLeast(0.dp),
            ).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = if (limited) Alignment.Center else Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (limited) 8.dp else 32.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                when {
                    limited -> JointRoundOffer(state.offer, vm::refresh, reward, openPremium)
                    state.catalog == null -> SetupSkeleton()
                    else -> {
                        if (state.catalog.dailyFreeRounds != null) {
                            RoomSetup(
                                draft = state.draft,
                                enabled = !state.busy,
                                onMode = vm::mode,
                                onSize = vm::size,
                                onName = vm::name,
                            )
                        }
                        RoomContentTabs(state.type, !state.busy, vm::selectType)
                        JointSelection(state, vm::select, vm::refresh)
                    }
                }
                JointNotice(state.notice, state.error, state.busy, vm::refresh)
            }
        }
    }
}
