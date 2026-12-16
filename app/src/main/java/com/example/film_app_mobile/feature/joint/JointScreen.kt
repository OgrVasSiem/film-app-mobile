package com.example.film_app_mobile.feature.joint

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.R
import com.example.film_app_mobile.ads.PackInterstitial
import com.example.film_app_mobile.ads.StickyBanner
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.feature.joint.components.JointResults
import com.example.film_app_mobile.feature.joint.components.JointSelection
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.feature.joint.botomSheets.JointSheets
import com.example.film_app_mobile.feature.joint.components.JointDeck
import com.example.film_app_mobile.feature.joint.components.JointNote
import com.example.film_app_mobile.feature.joint.components.JointRoomCard
import com.example.film_app_mobile.feature.joint.components.JointRoundOffer
import com.example.film_app_mobile.feature.joint.state.JointSheet

@Composable
internal fun JointRoute(
    type: ContentType,
    openPremium: () -> Unit,
    back: () -> Unit,
    showAds: Boolean,
    vm: JointViewModel = hiltViewModel(),
) {
    val state by vm.viewState.collectAsStateWithLifecycle()
    val room = state.room
    val offline = LocalOffline.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val activity = LocalActivity.current
    val completed = room?.status == "COMPLETED"
    val adsEnabled = showAds && state.catalog?.adsEnabled == true
    val ad = remember(room?.roomId, room?.round, activity, adsEnabled) {
        if (adsEnabled && room != null && activity != null) PackInterstitial(activity) else null
    }
    DisposableEffect(ad) { onDispose { ad?.dispose() } }
    LaunchedEffect(ad) {
        if (ad != null && activity != null) {
            (activity.application as ClickerApplication).adsReady.await()
            ad.preload()
        }
    }
    var showing by remember { mutableStateOf(false) }
    fun leaveRound(action: () -> Unit) {
        if (showing) return
        if (completed && room?.showInterstitialOnExit == true && ad != null &&
            activity != null && vm.claimExitAd(room)
        ) {
            showing = true
            ad.show(activity) {
                showing = false
                action()
            }
        } else action()
    }

    LaunchedEffect(lifecycle, offline, type) {
        vm.start(type)
        if (!offline) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { vm.resume() }
    }
    LaunchedEffect(lifecycle, room?.roomId, offline) {
        if (room != null && !offline) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { vm.observeRoom(room.roomId) }
        }
    }
    val exit = { leaveRound(back) }
    BackHandler(enabled = state.sheet == null && state.detail == null, onBack = exit)

    val active = room?.status == "ACTIVE"
    val waitingForVotes = active && room != null && room.cards.isNotEmpty() && state.current == null
    if (room != null && (completed || waitingForVotes) && room.cards.isNotEmpty()) {
        key(room.roomId, room.round) {
            JointResults(state, room, vm, showAds, offline || state.offline, exit) {
                leaveRound { vm.next() }
            }
        }
    } else if (room != null && active && !offline && !state.offline &&
        room.partner?.online == true && state.current != null
    ) {
        key(room.roomId, room.round) {
            JointDeck(state, room, vm, exit)
        }
    } else {
        Scaffold(
            containerColor = AppTheme.colors.background,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.joint_title),
                    background = AppTheme.colors.background,
                    back = exit,
                )
            },
            bottomBar = {
                Column {
                    if (room == null && !offline && state.hasRounds) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            JointButton(
                                R.string.joint_create,
                                enabled = !state.busy && state.canCreate,
                            ) { vm.create() }
                            if (state.catalog?.unlimited != true) {
                                JointNote(stringResource(R.string.joint_round_charge))
                            }
                        }
                    }
                    if (showAds && !active) StickyBanner()
                }
            },
        ) { padding ->
            val centerOffer = room == null && !offline && state.catalog != null && !state.hasRounds
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = if (centerOffer) Alignment.Center else Alignment.TopCenter,
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val shape = RoundedCornerShape(24.dp)
                    when {
                        room != null && room.status != "WAITING" && room.cards.isEmpty() && state.syncing ->
                            ContentSlot(Modifier.fillMaxWidth().height(320.dp))
                        room != null -> Column(
                            Modifier.fillMaxWidth().clip(shape)
                                .background(AppTheme.colors.surface)
                                .border(1.dp, AppTheme.colors.border, shape)
                        ) {
                            JointRoomCard(
                                state = state,
                                room = room,
                                vm = vm,
                                offline = offline,
                                openPremium = openPremium,
                            )
                        }
                        offline -> JointNote(stringResource(R.string.joint_offline))
                        state.catalog == null && state.error == null ->
                            ContentSlot(Modifier.fillMaxWidth().height(320.dp))
                        state.catalog != null && !state.hasRounds ->
                            JointRoundOffer(state, vm, openPremium)
                        else -> JointSelection(state, vm)
                    }
                    if (state.sheet == null) {
                        state.notice?.let { JointNote(stringResource(it), AppTheme.colors.accent) }
                        state.error?.let {
                            JointNote(stringResource(it), AppTheme.colors.swipeDislike)
                            JointButton(R.string.retry, enabled = !state.busy) { vm.refresh() }
                        }
                    }
                }
            }
        }
    }
    JointSheets(state, vm, openPremium, close = { leaveRound { vm.close() } })
}
