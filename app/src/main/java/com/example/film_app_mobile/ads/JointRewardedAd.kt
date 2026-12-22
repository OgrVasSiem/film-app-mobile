package com.example.film_app_mobile.ads

import android.app.Activity
import com.example.film_app_mobile.BuildConfig
import com.yandex.mobile.ads.common.*
import com.yandex.mobile.ads.rewarded.*
import java.util.UUID

internal class JointRewardedAd(
    private val activity: Activity,
    private val earned: (String) -> Unit,
    private val shown: () -> Unit = {},
    private val finished: (Boolean) -> Unit,
) : RewardedAdLoadListener, RewardedAdEventListener {
    private val loader = RewardedAdLoader(activity)
    private val eventId = UUID.randomUUID().toString()
    private var ad: RewardedAd? = null
    private var disposed = false

    fun load() {
        loader.loadAd(AdRequest.Builder(BuildConfig.REWARDED_ID).build(), this)
    }

    override fun onAdLoaded(rewarded: RewardedAd) {
        if (disposed) return
        if (activity.isFinishing || activity.isDestroyed) {
            finished(false)
            return
        }
        ad = rewarded
        rewarded.setAdEventListener(this)
        rewarded.show(activity)
    }

    override fun onAdFailedToLoad(error: AdRequestError) = finished(false)
    override fun onAdFailedToShow(error: AdError) = finished(false)
    override fun onAdDismissed() = finished(true)
    override fun onAdShown() = shown()
    override fun onAdClicked() = Unit
    override fun onAdImpression(data: ImpressionData?) = Unit
    override fun onRewarded(reward: Reward) = earned(eventId)

    fun dispose() {
        disposed = true
        loader.cancelLoading()
        ad?.setAdEventListener(null)
        ad = null
    }
}
