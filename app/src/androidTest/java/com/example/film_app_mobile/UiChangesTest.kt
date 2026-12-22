package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.example.film_app_mobile.ads.BannerPremiumButton
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.components.deck.SwipeScreen
import com.example.film_app_mobile.components.dialogs.DeckFinishedDialog
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.Period
import com.example.film_app_mobile.feature.premium.PremiumRoute
import com.example.film_app_mobile.navigation.AppNavDisplay
import com.example.film_app_mobile.navigation.BottomAppBar
import com.example.film_app_mobile.navigation.Page
import com.example.film_app_mobile.presentation.RequestStatus
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiChangesTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val film = Film(
        1, "Title", "First line\nSecond line\nThird line\nFourth line",
        null, 2026, null, emptyList(), null, emptyList(), rating = 8.5,
    )

    @Test
    fun shortButTruncatedDescriptionExpandsAndCollapses() {
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent { AppTheme { FilmDetailSheet(film, dismiss = {}) } }
        }
        val expand = activity.getString(R.string.detail_expand)
        val collapse = activity.getString(R.string.detail_collapse)
        compose.onNodeWithText(expand).performScrollTo().performClick()
        compose.onNodeWithText(collapse).performScrollTo().performClick()
        compose.onNodeWithText(expand).assertExists()
    }

    @Test
    fun ratingAndPremiumDoNotCoverUndo() {
        val activity = compose.activity
        var undos = 0
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    SwipeScreen(
                        title = "Title", subtitle = null, cards = listOf(film), type = ContentType.FILM,
                        status = RequestStatus.Success, premium = true, adsEnabled = false, decisions = 1,
                        back = {}, open = {}, choose = { _, _, _ -> }, action = {}, undo = { undos++ },
                    )
                }
            }
        }
        val undo = compose.onNodeWithContentDescription(activity.getString(R.string.deck_undo_vote))
        val score = compose.onNodeWithText(activity.getString(R.string.rating_value, 8.5))
        val badge = compose.onNodeWithText(activity.getString(R.string.pack_premium_label))
        assertTrue(undo.fetchSemanticsNode().boundsInRoot.right < score.fetchSemanticsNode().boundsInRoot.left)
        assertTrue(score.fetchSemanticsNode().boundsInRoot.bottom <= badge.fetchSemanticsNode().boundsInRoot.top)
        undo.performClick()
        compose.runOnIdle { assertEquals(1, undos) }
    }

    @Test
    fun tabsKeepStateAndBannerActionReturnsToSameTab() {
        val activity = compose.activity
        var opened = 0
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    var tab by remember { mutableStateOf<Page>(Page.Home) }
                    var premium by remember { mutableStateOf(false) }
                    val pages = buildList<NavKey> {
                        add(Page.Home)
                        if (tab != Page.Home) add(tab)
                        if (premium) add(Page.Premium())
                    }
                    Column {
                        AppNavDisplay(
                            Modifier.weight(1f), pages, { premium = false },
                            entryProvider {
                                entry<Page.Home> { Text("Home") }
                                entry<Page.Library> {
                                    val id = rememberSaveable { ++opened }
                                    Text("Library $id")
                                }
                                entry<Page.Profile> { Text("Profile") }
                                entry<Page.Review> { Text("Review") }
                                entry<Page.Premium> { PremiumRoute(back = { premium = false }) }
                            }
                        )
                        if (!premium) {
                            BottomAppBar(tab) { tab = it }
                            BannerPremiumButton { premium = true }
                        }
                    }
                }
            }
        }
        for (id in listOf(R.string.library_title, R.string.profile_title, R.string.library_title)) {
            compose.onNodeWithText(activity.getString(id)).performClick()
            compose.onNodeWithText(if (id == R.string.library_title) "Library 1" else "Profile").assertIsDisplayed()
        }
        compose.onNodeWithContentDescription(activity.getString(R.string.banner_premium)).performClick()
        compose.onNodeWithText(activity.getString(R.string.premium_sheet_title)).assertIsDisplayed()
        compose.onNodeWithContentDescription(activity.getString(R.string.nav_back)).performClick()
        compose.onNodeWithText("Library 1").assertIsDisplayed()
        assertEquals(1, opened)
    }

    @Test
    fun categoryDialogsUseTheirOwnTitles() {
        val activity = compose.activity
        var deck by mutableStateOf<DeckSource>(DeckSource.Personal)
        compose.runOnUiThread {
            activity.setContent {
                AppTheme { DeckFinishedDialog(deck, ContentType.SERIES, null, dismiss = {}) }
            }
        }
        compose.onAllNodes(isDialog()).assertCountEquals(0)
        val periods = mapOf(
            Period.DAY to R.string.finished_today_title,
            Period.MONTH to R.string.finished_month_title,
            Period.HOLIDAY to R.string.finished_holiday_title,
        )
        for ((period, title) in periods) {
            compose.runOnIdle { deck = DeckSource.Periodic(period) }
            compose.onNodeWithText(activity.getString(title)).assertIsDisplayed()
            if (period == Period.DAY) compose.onNodeWithText(activity.getString(R.string.finished_today_series)).assertExists()
        }
        compose.runOnIdle { deck = DeckSource.Editorial(2) }
        compose.onNodeWithText(activity.getString(R.string.exhausted_title)).assertIsDisplayed()
    }
}
