package com.example.film_app_mobile.ads

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.film_app_mobile.BuildConfig
import com.example.film_app_mobile.ClickerApplication
import com.yandex.mobile.ads.banner.BannerAdSize
import com.yandex.mobile.ads.banner.BannerAdView
import com.yandex.mobile.ads.common.AdRequest
import kotlin.math.roundToInt

@Composable
internal fun StickyBanner() {
    val context = LocalContext.current
    val ready by
        produceState(false, context) {
            (context.applicationContext as ClickerApplication).adsReady.await()
            value = true
        }
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("sticky-banner")) {
        val width = maxWidth.value.roundToInt().coerceAtLeast(1)
        val size = remember(context, width) { BannerAdSize.fixed(context, width, 40) }
        val height = 40.dp
        Spacer(Modifier.height(height))
        if (ready)
            key(size) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(height),
                    factory = {
                        BannerAdView(it).apply {
                            setAdSize(size)
                            loadAd(AdRequest.Builder(BuildConfig.BANNER_ID).build())
                        }
                    },
                    onRelease = { it.destroy() },
                )
            }
    }
}
