package com.example.film_app_mobile.ads

import android.app.Activity
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.core.models.RewardVideoResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

private const val LoadTimeoutMillis = 15_000L

// Ждём закрытия видео, чтобы при переходе на новую колоду не снять слушатель SDK.
internal suspend fun playDeckReward(activity: Activity): RewardVideoResult {
    val started = CompletableDeferred<Unit>()
    val closed = CompletableDeferred<Boolean>()
    var earned: RewardVideoResult.Earned? = null
    var video: JointRewardedAd? = null

    try {
        val loaded = withTimeoutOrNull(LoadTimeoutMillis) {
            (activity.application as ClickerApplication).adsReady.await()
            video = JointRewardedAd(
                activity = activity,
                earned = { id -> earned = RewardVideoResult.Earned(id) },
                shown = { started.complete(Unit) },
                finished = { dismissed ->
                    closed.complete(dismissed)
                    started.complete(Unit)
                },
            )
            video?.load()
            started.await()
        }
        if (loaded == null) return RewardVideoResult.Unavailable

        // Ограничение времени относится только к загрузке, просмотр может быть длиннее.
        val dismissed = closed.await()
        return earned ?: if (dismissed) RewardVideoResult.Skipped else RewardVideoResult.Unavailable
    } catch (cancelled: CancellationException) {
        return earned ?: throw cancelled
    } catch (_: Exception) {
        return earned ?: RewardVideoResult.Unavailable
    } finally {
        video?.dispose()
    }
}
