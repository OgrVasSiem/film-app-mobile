package com.example.film_app_mobile.ads

import android.util.Log
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.film_app_mobile.BuildConfig
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.yandex.mobile.ads.banner.BannerAdEventListener
import com.yandex.mobile.ads.banner.BannerAdSize
import com.yandex.mobile.ads.banner.BannerAdView
import com.yandex.mobile.ads.common.AdRequest
import com.yandex.mobile.ads.common.AdRequestError
import com.yandex.mobile.ads.common.ImpressionData

internal val LocalBannerPremium = staticCompositionLocalOf<(() -> Unit)?> { null }

private const val BannerHeight = 50
private const val BannerWidth = 320
private const val LogTag = "KinozavrBanner"

@Composable
internal fun StickyBanner(
    listener: BannerAdEventListener = BannerEvents,
    visible: Boolean = true,
) {
    val openPremium = LocalBannerPremium.current
    val context = LocalContext.current
    val ready by produceState(false, context) {
        (context.applicationContext as ClickerApplication).adsReady.await()
        value = true
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
            .height(if (visible) BannerHeight.dp else 0.dp)
            .clipToBounds()
            .then(if (visible) Modifier.testTag("sticky-banner") else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val gutter = if (openPremium == null) 0.dp else 48.dp
        val width = minOf(BannerWidth, (maxWidth - gutter).value.toInt())
        if (ready && width > 0) {
            key(width, listener) {
                var loaded by remember { mutableStateOf(false) }
                // Keep a loaded view attached during Premium, with no hidden ad requests.
                if (visible || loaded) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AndroidView(
                            modifier = Modifier.requiredSize(width.dp, BannerHeight.dp),
                            factory = { viewContext ->
                                BannerAdView(viewContext).apply {
                                    setAdSize(BannerAdSize.fixed(viewContext, width, BannerHeight))
                                    setBannerAdEventListener(object : BannerAdEventListener by listener {
                                        override fun onAdLoaded() {
                                            loaded = true
                                            listener.onAdLoaded()
                                        }

                                        override fun onAdFailedToLoad(error: AdRequestError) {
                                            loaded = false
                                            listener.onAdFailedToLoad(error)
                                        }
                                    })
                                    Log.i(LogTag, "Request ${BuildConfig.BANNER_ID} ${width}x${BannerHeight}dp")
                                    loadAd(AdRequest.Builder(BuildConfig.BANNER_ID).build())
                                }
                            },
                            update = { view ->
                                view.visibility = if (visible) View.VISIBLE else View.INVISIBLE
                            },
                            onRelease = {
                                it.setBannerAdEventListener(null)
                                it.destroy()
                            },
                        )
                        if (openPremium != null) {
                            if (visible && loaded) BannerPremiumButton(openPremium)
                            else Spacer(Modifier.size(gutter))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BannerPremiumButton(openPremium: () -> Unit) {
    IconButton(onClick = openPremium, modifier = Modifier.size(48.dp)) {
        Icon(
            painter = painterResource(R.drawable.sheet_x),
            contentDescription = stringResource(R.string.banner_premium),
            tint = AppTheme.colors.textSecondary,
            modifier = Modifier
                .size(30.dp)
                .background(AppTheme.colors.surface, CircleShape)
                .padding(7.dp),
        )
    }
}

private object BannerEvents : BannerAdEventListener {
    override fun onAdLoaded() {
        Log.i(LogTag, "Loaded")
    }

    override fun onAdFailedToLoad(error: AdRequestError) {
        Log.w(LogTag, "Load failed (${error.code}): ${error.description}")
    }

    override fun onImpression(data: ImpressionData?) {
        Log.i(LogTag, "Impression")
    }

    override fun onAdClicked() = Unit
}
