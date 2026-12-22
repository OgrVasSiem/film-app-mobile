package com.example.film_app_mobile.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.film_app_mobile.ads.rememberRoundExit
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.components.TrackRequest
import com.example.film_app_mobile.components.room.JointHistoryViewModel
import com.example.film_app_mobile.components.room.RoomDialogs
import com.example.film_app_mobile.components.room.RoomDialogsViewModel
import com.example.film_app_mobile.navigation.state.navigationState
import com.example.film_app_mobile.presentation.room.RoomSession

internal class RoomNavigation(
    val page: Page.Room,
    val session: RoomSession,
    val dialogs: RoomDialogsViewModel,
    val history: JointHistoryViewModel,
    val adsEnabled: Boolean,
    val bannerEnabled: Boolean,
    val openPremium: () -> Unit,
    val leaveRound: (() -> Unit) -> Unit,
    val back: () -> Unit,
)

@Composable
internal fun rememberRoomNavigation(
    start: Page.RoomSetup,
    showAds: Boolean,
    openPremium: () -> Unit,
    back: () -> Unit,
    owner: ViewModelStoreOwner = rememberViewModelStoreOwner(),
    navigation: RoomNavigationViewModel = hiltViewModel(owner),
    history: JointHistoryViewModel = hiltViewModel(owner),
): RoomNavigation {
    val session = navigation.session
    val dialogs = viewModel<RoomDialogsViewModel>(owner) {
        RoomDialogsViewModel(session)
    }
    val snapshot = session.snapshot.collectAsStateWithLifecycle()
    val offline = LocalOffline.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Only route changes should invalidate the app's navigation, not each vote or heartbeat.
    val state by remember(snapshot, start, offline) {
        derivedStateOf { snapshot.value.navigationState(start, offline) }
    }
    val adsEnabled = showAds && state.adsEnabled
    val leaveRound = rememberRoundExit(
        roomId = state.roomId,
        round = state.round,
        adsEnabled = adsEnabled,
        current = { session.snapshot.value.room },
        claim = session.repo::claimExitAd,
    )

    LaunchedEffect(lifecycle, offline, start, navigation) {
        if (!offline) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            navigation.observe(start)
        }
    }
    LifecycleResumeEffect(navigation) {
        onPauseOrDispose {
            session.protectGuest()
            if (session.snapshot.value.passing) dialogs.hideGuestContent()
        }
    }
    TrackRequest(
        status = state.request,
        retry = session::refresh,
    )
    return RoomNavigation(
        page = state.page,
        session = session,
        dialogs = dialogs,
        history = history,
        adsEnabled = adsEnabled,
        bannerEnabled = adsEnabled && !state.restoring && state.page != Page.PhoneTransfer,
        openPremium = openPremium,
        leaveRound = leaveRound,
    ) {
        val room = session.snapshot.value.room
        when {
            state.page == Page.PhoneTransfer -> Unit
            room?.local == true && room.activeSeat == 2 && room.status == "ACTIVE" -> {
                dialogs.hideGuestContent()
                session.protectGuest()
            }
            else -> leaveRound(back)
        }
    }
}

@Composable
internal fun RoomNavigation.Dialogs() {
    if (page != Page.PhoneTransfer) {
        RoomDialogs(session, dialogs, history, openPremium, leaveRound)
    }
}
