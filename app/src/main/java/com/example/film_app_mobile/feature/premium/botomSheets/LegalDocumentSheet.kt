package com.example.film_app_mobile.feature.premium.botomSheets

import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.botomSheets.AppBottomSheet

@Composable
internal fun LegalDocumentSheet(title: Int?, dismiss: () -> Unit) {
    if (title == null) return
    AppBottomSheet(
        dismiss = dismiss,
        title = stringResource(title),
    ) {
        AndroidView(
            modifier =
                Modifier.fillMaxWidth().height(LocalConfiguration.current.screenHeightDp.dp * .62f),
            factory = { context ->
                WebView(context).apply {
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.blockNetworkLoads = true
                    val file = if (title == R.string.privacy_title) "privacy" else "terms"
                    val html =
                        context.assets.open("legal/$file.html").bufferedReader().use {
                            it.readText()
                        }
                    loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                }
            },
            onRelease = { it.destroy() },
        )
    }
}
