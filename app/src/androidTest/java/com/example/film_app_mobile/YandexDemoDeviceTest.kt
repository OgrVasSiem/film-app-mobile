package com.example.film_app_mobile

import android.widget.FrameLayout
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.yandex.mobile.ads.banner.*
import com.yandex.mobile.ads.common.*
import com.yandex.mobile.ads.interstitial.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.*

class YandexDemoDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun testInventory() {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("liveAds") == "true")
        val activity = compose.activity
        runBlocking {
            withTimeout(60000) { (activity.application as ClickerApplication).adsReady.await() }
        }
        val banner = CompletableFuture<String>()
        val interstitial = CompletableFuture<String>()
        lateinit var loader: InterstitialAdLoader
        compose.runOnUiThread {
            val bannerView =
                BannerAdView(activity).apply {
                    setAdSize(BannerAdSize.sticky(activity, 320))
                    setBannerAdEventListener(
                        object : BannerAdEventListener {
                            override fun onAdLoaded() {
                                banner.complete("loaded")
                            }

                            override fun onAdFailedToLoad(error: AdRequestError) {
                                banner.complete("error " + error.code + " " + error.description)
                            }

                            override fun onAdClicked() = Unit

                            override fun onImpression(data: ImpressionData?) = Unit
                        }
                    )
                    loadAd(AdRequest.Builder("demo-banner-yandex").build())
                }
            activity.setContentView(FrameLayout(activity).apply { addView(bannerView) })
            loader = InterstitialAdLoader(activity)
            loader.loadAd(
                AdRequest.Builder("demo-interstitial-yandex").build(),
                object : InterstitialAdLoadListener {
                    override fun onAdFailedToLoad(error: AdRequestError) {
                        interstitial.complete("error " + error.code + " " + error.description)
                    }

                    override fun onAdLoaded(interstitialAd: InterstitialAd) {
                        interstitialAd.setAdEventListener(
                            object : InterstitialAdEventListener {
                                override fun onAdShown() {
                                    interstitial.complete("shown")
                                }

                                override fun onAdFailedToShow(adError: AdError) {
                                    interstitial.complete("show error " + adError.description)
                                }

                                override fun onAdDismissed() = Unit

                                override fun onAdClicked() = Unit

                                override fun onAdImpression(impressionData: ImpressionData?) = Unit
                            }
                        )
                        interstitialAd.show(activity)
                    }
                },
            )
        }
        try {
            try {
                CompletableFuture.allOf(banner, interstitial).get(60, TimeUnit.SECONDS)
            } catch (_: java.util.concurrent.TimeoutException) {
                // Report both network results, including a missing callback.
            }
            val bannerResult = banner.getNow("timeout")
            val interstitialResult = interstitial.getNow("timeout")
            Assert.assertEquals(
                "banner=$bannerResult interstitial=$interstitialResult",
                "loaded/shown",
                "$bannerResult/$interstitialResult",
            )
        } finally {
            compose.runOnUiThread { loader.cancelLoading() }
        }
    }
}
