package com.example.film_app_mobile.ads

import android.util.Log
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.film_app_mobile.BuildConfig
import com.example.film_app_mobile.ClickerApplication
import com.yandex.mobile.ads.banner.BannerAdEventListener
import com.yandex.mobile.ads.banner.BannerAdSize
import com.yandex.mobile.ads.banner.BannerAdView
import com.yandex.mobile.ads.common.AdRequest
import com.yandex.mobile.ads.common.AdRequestError
import com.yandex.mobile.ads.common.ImpressionData

private const val BannerHeight = 50
private const val BannerWidth = 320
private const val LogTag = "KinozavrBanner"

@Composable
internal fun StickyBanner(listener: BannerAdEventListener = BannerEvents) {
    val context = LocalContext.current
    val ready by produceState(false, context) {
        (context.applicationContext as ClickerApplication).adsReady.await()
        value = true
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().height(BannerHeight.dp).testTag("sticky-banner"),
        contentAlignment = Alignment.Center,
    ) {
        val width = minOf(BannerWidth, maxWidth.value.toInt())
        if (ready && width > 0) {
            key(width, listener) {
                AndroidView(
                    modifier = Modifier.size(width.dp, BannerHeight.dp),
                    factory = { viewContext ->
                        BannerAdView(viewContext).apply {
                            setAdSize(BannerAdSize.fixed(viewContext, width, BannerHeight))
                            setBannerAdEventListener(listener)
                            Log.i(LogTag, "Request ${BuildConfig.BANNER_ID} ${width}x${BannerHeight}dp")
                            loadAd(AdRequest.Builder(BuildConfig.BANNER_ID).build())
                        }
                    },
                    onRelease = {
                        it.setBannerAdEventListener(null)
                        it.destroy()
                    },
                )
            }
        }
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
