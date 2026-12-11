package com.example.film_app_mobile.ads

import android.app.Activity
import com.example.film_app_mobile.BuildConfig
import com.yandex.mobile.ads.common.*
import com.yandex.mobile.ads.interstitial.*

internal class PackInterstitial(activity: Activity) : InterstitialAdLoadListener {
    private val loader = InterstitialAdLoader(activity)
    private var ad: InterstitialAd? = null
    private var disposed = false

    fun preload() {
        loader.loadAd(AdRequest.Builder(BuildConfig.INTERSTITIAL_ID).build(), this)
    }

    override fun onAdLoaded(interstitialAd: InterstitialAd) {
        if (!disposed) ad = interstitialAd
    }

    override fun onAdFailedToLoad(error: AdRequestError) = Unit

    fun show(activity: Activity, finished: () -> Unit) {
        val loaded = ad
        if (BuildConfig.DEBUG)
            android.util.Log.d("PackInterstitial", "Exit event, ad ready=" + (loaded != null))
        if (loaded == null || activity.isFinishing || activity.isDestroyed) {
            finished()
            return
        }
        loaded.setAdEventListener(
            object : InterstitialAdEventListener {
                override fun onAdShown() {
                    if (BuildConfig.DEBUG) android.util.Log.d("PackInterstitial", "Ad shown")
                }

                override fun onAdClicked() = Unit

                override fun onAdImpression(impressionData: ImpressionData?) = Unit

                override fun onAdFailedToShow(adError: AdError) = finish()

                override fun onAdDismissed() = finish()

                private fun finish() {
                    if (ad !== loaded || disposed) return
                    loaded.setAdEventListener(null)
                    ad = null
                    finished()
                }
            }
        )
        loaded.show(activity)
    }

    fun dispose() {
        disposed = true
        loader.cancelLoading()
        ad?.setAdEventListener(null)
        ad = null
    }
}
