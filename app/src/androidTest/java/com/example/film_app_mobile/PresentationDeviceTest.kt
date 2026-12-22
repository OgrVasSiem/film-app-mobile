package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.os.Build
import android.view.KeyEvent
import android.view.inspector.WindowInspector
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.core.models.Film
import org.junit.Rule
import org.junit.Test

class PresentationDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun detailPosterOpensInFullAndBackKeepsDetails() {
        val film = Film(7, "Poster fixture", "", "android.resource://com.kinozavr.app.debug/" + R.drawable.ic_library,
            2025, null, emptyList(), null, emptyList(), rating = 8.0)
        compose.runOnUiThread {
            compose.activity.setContent { AppTheme { FilmDetailSheet(film, dismiss = {}) } }
        }
        val thumbnail = compose.onNodeWithContentDescription(film.title)
        val width = thumbnail.fetchSemanticsNode().boundsInRoot.width
        val windows = if (Build.VERSION.SDK_INT >= 29) {
            WindowInspector.getGlobalWindowViews().toSet()
        } else emptySet()
        thumbnail.performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithContentDescription(film.title).fetchSemanticsNodes()
                .any { it.boundsInRoot.width > width * 1.5f }
        }
        // Semantics can be visible before the OS has given the dialog input focus.
        if (Build.VERSION.SDK_INT >= 29) {
            compose.waitUntil(5000) {
                WindowInspector.getGlobalWindowViews().any { it !in windows && it.hasWindowFocus() }
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(5000) {
            compose.onAllNodesWithContentDescription(film.title).fetchSemanticsNodes()
                .none { it.boundsInRoot.width > width * 1.5f }
        }
        compose.onNodeWithContentDescription(film.title).assertIsDisplayed()
        compose.onNodeWithText(film.title).assertIsDisplayed()
    }
}
