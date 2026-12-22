package com.example.film_app_mobile.ads

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.core.models.JointRoom

@Composable
internal fun rememberRoundExit(
    roomId: Long?,
    round: Int?,
    current: () -> JointRoom?,
    adsEnabled: Boolean,
    claim: (JointRoom) -> Boolean,
): (() -> Unit) -> Unit {
    val activity = LocalActivity.current
    val ad = remember(roomId, round, activity, adsEnabled) {
        if (adsEnabled && roomId != null && activity != null) PackInterstitial(activity) else null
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
        val room = current()
        if (room?.status == "COMPLETED" && room.roomId == roomId && room.round == round &&
            room.showInterstitialOnExit && ad != null &&
            activity != null && claim(room)
        ) {
            showing = true
            ad.show(activity) {
                showing = false
                action()
            }
        } else action()
    }

    return ::leaveRound
}
