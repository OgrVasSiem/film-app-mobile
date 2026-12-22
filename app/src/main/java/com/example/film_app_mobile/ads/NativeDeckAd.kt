package com.example.film_app_mobile.ads

import android.util.Log
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.film_app_mobile.BuildConfig
import com.example.film_app_mobile.ClickerApplication
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.yandex.mobile.ads.common.AdBindingResult
import com.yandex.mobile.ads.common.AdRequest
import com.yandex.mobile.ads.nativeads.NativeAd
import com.yandex.mobile.ads.nativeads.NativeAdEventListener
import com.yandex.mobile.ads.nativeads.NativeAdLoadResult
import com.yandex.mobile.ads.nativeads.NativeAdLoader
import kotlinx.coroutines.CancellationException

internal typealias DeckAd = @Composable (onFailure: () -> Unit) -> Unit

private const val Tag = "KinozavrNative"

@Composable
internal fun rememberNativeDeckAd(listener: NativeAdEventListener? = null): DeckAd? {
    val context = LocalContext.current
    val content by produceState<DeckAd?>(null, context, listener) {
        (context.applicationContext as ClickerApplication).adsReady.await()
        val loader = NativeAdLoader(context)
        try {
            val request = AdRequest.Builder(BuildConfig.NATIVE_ID).build()
            when (val result = loader.loadAd(request)) {
                is NativeAdLoadResult.Success -> {
                    val ad = result.ad
                    ad.setNativeAdEventListener(listener)
                    value = { onFailure -> NativeDeckAd(ad, onFailure) }
                    awaitDispose { ad.setNativeAdEventListener(null) }
                }
                is NativeAdLoadResult.Failure -> Log.d(Tag, "Load failed: ${result.error.code}")
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w(Tag, "Native ad unavailable: ${error.javaClass.simpleName}")
        } finally {
            loader.cancelLoading()
        }
    }
    return content
}

@Composable
private fun NativeDeckAd(ad: NativeAd, onFailure: () -> Unit) {
    val colors = AppTheme.colors
    val failure by rememberUpdatedState(onFailure)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 430.dp || LocalDensity.current.fontScale > 1.2f
        val height = constraints.maxHeight
        key(ad, colors, compact, height) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    val layout = NativeDeckLayout(context, colors, compact, height)
                    val result = layout.bind(ad)
                    if (result is AdBindingResult.Failure) {
                        Log.w(Tag, "Binding failed: ${result.missingAssetName}")
                        layout.view.post { failure() }
                    }
                    layout.view
                },
            )
        }
    }
}
