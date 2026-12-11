package com.example.film_app_mobile.feature.deck.components

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.ads.PackInterstitial
import com.example.film_app_mobile.feature.deck.state.DeckState

@Composable
internal fun PackCompletion(state: DeckState, adsEnabled: Boolean, home: () -> Unit) {
    val activity = LocalActivity.current
    val interstitial =
        remember(activity, adsEnabled) {
            if (activity != null && adsEnabled) PackInterstitial(activity) else null
        }
    DisposableEffect(interstitial) { onDispose { interstitial?.dispose() } }
    LaunchedEffect(interstitial) {
        if (interstitial != null && activity != null) {
            (activity.application as ClickerApplication).adsReady.await()
            interstitial.preload()
        }
    }

    val navigate by rememberUpdatedState(home)
    var attempted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.completed, interstitial) {
        if (state.completed) {
            if (
                interstitial != null &&
                    activity != null &&
                    !attempted
            ) {
                attempted = true
                interstitial.show(activity) { navigate() }
            } else navigate()
        }
    }
}
