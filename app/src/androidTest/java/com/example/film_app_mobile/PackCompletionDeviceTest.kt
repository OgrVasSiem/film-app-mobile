package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.core.view.allViews
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.deck.components.PackCompletion
import com.example.film_app_mobile.navigation.MovieApp
import com.yandex.mobile.ads.banner.BannerAdView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PackCompletionDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun confirmedCompletionReturnsHomeOnce() {
        val activity = compose.activity
        var returns = 0
        compose.runOnUiThread {
            activity.setContent {
                AppTheme { PackCompletion(confirmed = true, adsEnabled = false) { returns++ } }
            }
        }
        compose.runOnIdle { assertEquals(1, returns) }
        compose.onNodeWithText(activity.getString(R.string.finished_pack)).assertDoesNotExist()
    }

    @Test
    fun demoBannerOpensPremiumAndResumesHome() {
        val activity = compose.activity
        org.junit.Assume.assumeTrue(BuildConfig.BANNER_ID == "demo-banner-yandex")
        compose.runOnUiThread {
            activity.setContent { AppTheme { MovieApp(signedIn = true, adsEnabled = true) } }
        }
        val label = activity.getString(R.string.banner_premium)
        compose.waitUntil(20000) { compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty() }
        fun banner() = activity.window.decorView.allViews.filterIsInstance<BannerAdView>().single()
        val original = compose.runOnIdle { banner() }
        compose.onNodeWithContentDescription(label).assertIsDisplayed().performClick()
        compose.onNodeWithText(activity.getString(R.string.premium_sheet_title)).assertIsDisplayed()
        compose.onNodeWithTag("sticky-banner").assertDoesNotExist()
        compose.runOnIdle { assertFalse(original.isShown) }
        compose.onNodeWithContentDescription(activity.getString(R.string.nav_back)).performClick()
        compose.onNodeWithTag("sticky-banner").assertIsDisplayed()
        compose.onNodeWithContentDescription(label).assertIsDisplayed()
        compose.runOnIdle {
            assertSame(original, banner())
            assertTrue(original.isShown)
        }
    }

    @Test
    fun bannerFollowsSessionAndEntitlement() {
        val activity = compose.activity
        var signedIn by mutableStateOf(false)
        var adsEnabled by mutableStateOf(true)
        var premium by mutableStateOf(false)
        compose.runOnUiThread {
            activity.setContent { AppTheme { MovieApp(signedIn, adsEnabled, premium) } }
        }
        compose.onNodeWithTag("sticky-banner").assertDoesNotExist()
        compose.runOnIdle { signedIn = true }
        compose.waitUntil(20000) {
            compose.onAllNodesWithTag("sticky-banner").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("sticky-banner").assertIsDisplayed()
        compose.runOnIdle { premium = true }
        compose.onNodeWithTag("sticky-banner").assertDoesNotExist()
        compose.runOnIdle { premium = false }
        compose.onNodeWithTag("sticky-banner").assertIsDisplayed()
        compose.runOnIdle { adsEnabled = false }
        compose.onNodeWithTag("sticky-banner").assertDoesNotExist()
    }
}
