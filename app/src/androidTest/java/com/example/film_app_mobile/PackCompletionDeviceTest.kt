package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.deck.components.PackCompletion
import com.example.film_app_mobile.feature.deck.state.DeckState
import com.example.film_app_mobile.navigation.MovieApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PackCompletionDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun completionReturnsHomeWithoutDialog() {
        val activity = compose.activity
        var returns = 0
        compose.runOnUiThread {
            activity.setContent {
                AppTheme { PackCompletion(DeckState(completed = true), false) { returns++ } }
            }
        }
        compose.runOnIdle { assertEquals(1, returns) }
        compose.onNodeWithText(activity.getString(R.string.finished_pack)).assertDoesNotExist()
    }

    @Test
    fun bannerFollowsSessionAndEntitlement() {
        val activity = compose.activity
        var signedIn by mutableStateOf(false)
        var adsEnabled by mutableStateOf(true)
        compose.runOnUiThread {
            activity.setContent { AppTheme { MovieApp(signedIn, adsEnabled) } }
        }
        compose.onNodeWithTag("sticky-banner").assertDoesNotExist()
        compose.runOnIdle { signedIn = true }
        compose.waitUntil(20000) {
            compose.onAllNodesWithTag("sticky-banner").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("sticky-banner").assertIsDisplayed()
        compose.runOnIdle { adsEnabled = false }
        compose.onNodeWithTag("sticky-banner").assertDoesNotExist()
    }
}
