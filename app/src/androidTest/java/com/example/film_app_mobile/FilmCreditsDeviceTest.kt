package com.example.film_app_mobile

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.filters.SdkSuppress
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.library.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.ui.model.Film
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FilmCreditsDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun directorPhotoAndFallbacksInDetails() {
        MockWebServer().use { server ->
            server.start()
            val color = android.graphics.Color.rgb(156, 22, 104)
            val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
            val png = ByteArrayOutputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                output.toByteArray()
            }
            server.dispatcher = object : mockwebserver3.Dispatcher() {
                override fun dispatch(request: mockwebserver3.RecordedRequest): MockResponse =
                    if (request.url.encodedPath == "/director") MockResponse.Builder()
                        .addHeader("Content-Type", "image/png").body(Buffer().write(png)).build()
                    else MockResponse.Builder().code(404).build()
            }

            val context = compose.activity.applicationContext
            val original = SingletonImageLoader.get(context)
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                val originalRequest = chain.request()
                val request = originalRequest.newBuilder()
                    .url(server.url(originalRequest.url.encodedPath)).build()
                chain.proceed(request)
            }.build()
            val loader = ImageLoader.Builder(context)
                .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
                .build()
            val film = Film(
                id = 42, title = "Fixture", description = "", posterUrl = null, year = null,
                director = "Director", actors = listOf("Missing", "Unavailable"),
                durationMinutes = null, genres = emptyList(),
                personPhotos = mapOf(
                    "Director" to "https://portraits.test/director",
                    "Unavailable" to "https://portraits.test/unavailable",
                ),
            )
            fun portraitColor(name: String): Int {
                val pixels = compose.onNodeWithText(name).captureToImage().toPixelMap()
                return pixels[pixels.width / 2, pixels.width / 3].toArgb()
            }

            try {
                SingletonImageLoader.setUnsafe(loader)
                compose.runOnUiThread {
                    compose.activity.setContent { AppTheme { FilmDetailSheet(film, dismiss = {}) } }
                }
                compose.onNode(hasText("Director") and hasText(compose.activity.getString(R.string.detail_director)))
                    .performScrollTo().assertIsDisplayed()
                compose.waitUntil(10000) { portraitColor("Director") == color }
                compose.onNodeWithText("Missing").assertIsDisplayed()
                compose.onNodeWithText("Unavailable").performScrollTo().assertIsDisplayed()
                val paths = List(2) { server.takeRequest(5, TimeUnit.SECONDS)?.url?.encodedPath }
                assertEquals(setOf("/director", "/unavailable"), paths.toSet())
                assertNotEquals(color, portraitColor("Missing"))
                assertEquals(portraitColor("Missing"), portraitColor("Unavailable"))
            } finally {
                compose.runOnUiThread { compose.activity.setContent {} }
                SingletonImageLoader.setUnsafe(original)
                loader.shutdown()
            }
        }
    }
}
