package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.ads.DeckAd
import com.example.film_app_mobile.ads.StickyBanner
import com.example.film_app_mobile.ads.rememberNativeDeckAd
import com.example.film_app_mobile.components.deck.SwipeScreen
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.presentation.RequestStatus
import com.yandex.mobile.ads.common.ImpressionData
import com.yandex.mobile.ads.nativeads.NativeAdEventListener
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.*
import org.junit.Assume
import org.junit.Rule
import org.junit.Test

class DeckAdTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val film = Film(
        1, "Title", "First line\nSecond line\nThird line\nFourth line",
        null, 2026, null, emptyList(), null, emptyList(), rating = 8.5,
    )

    @Test
    fun sixteenthSlotKeepsFilmInSoloAndRoom() {
        val activity = compose.activity
        var decisions by mutableIntStateOf(14)
        var room by mutableStateOf(false)
        var votes = 0
        var opens = 0
        val ad: DeckAd = { Text("Test Ad") }
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    key(room) {
                        SwipeScreen(
                            title = "Deck", subtitle = null, cards = listOf(film),
                            type = if (room) ContentType.SERIES else ContentType.FILM,
                            status = RequestStatus.Success, premium = false, adsEnabled = true,
                            decisions = decisions, horizontalOnly = room, back = {}, action = {},
                            open = { opens++ },
                            choose = { _, _, _ -> votes++ },
                            undo = if (room) null else ({ fail() }),
                            loadAd = { ad },
                        )
                    }
                }
            }
        }
        val slot = compose.onNodeWithTag("swipe-ad")
        val deck = compose.onNodeWithTag("swipe-deck")
        val undo = compose.onNodeWithContentDescription(activity.getString(R.string.deck_undo_vote))
        for (joint in listOf(false, true)) {
            compose.runOnIdle {
                room = joint
                decisions = 14
            }
            val before = deck.fetchSemanticsNode().boundsInRoot
            for (count in listOf(15, 30)) {
                slot.assertDoesNotExist()
                compose.runOnIdle { decisions = count }
                slot.assertIsDisplayed()
                assertEquals(before, deck.fetchSemanticsNode().boundsInRoot)
                undo.assertDoesNotExist()
                compose.onNodeWithText("Title").assertDoesNotExist()
                if (count == 15) {
                    slot.performTouchInput { swipeLeft() }
                } else {
                    compose.onNodeWithContentDescription(activity.getString(R.string.will_watch)).performClick()
                }
                slot.assertDoesNotExist()
                compose.onNodeWithText("Title").assertIsDisplayed()
                if (!joint) undo.assertIsDisplayed()
                compose.runOnIdle { decisions = count - 1 }
                compose.runOnIdle { decisions = count }
                slot.assertDoesNotExist()
            }
            deck.performTouchInput { swipeRight() }
            compose.runOnIdle {
                assertEquals(if (joint) 2 else 1, votes)
                assertEquals(0, opens)
            }
        }
    }

    @Test
    fun adIsAlreadyUnderCardFifteenAndEveryButtonRevealsTheSameFilm() {
        val activity = compose.activity
        var decisions by mutableIntStateOf(0)
        var run by mutableIntStateOf(0)
        var loads = 0
        var binds = 0
        var votes = 0
        val ad: DeckAd = {
            DisposableEffect(Unit) {
                binds++
                onDispose {}
            }
            Text("Test ad")
        }
        val films = List(20) { film.copy(id = it + 1L, title = "Film ${it + 1}") }
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    key(run) {
                        SwipeScreen(
                            title = "Deck",
                            subtitle = null,
                            cards = films.drop(decisions).take(3),
                            type = ContentType.FILM,
                            status = RequestStatus.Success,
                            premium = false,
                            adsEnabled = true,
                            decisions = decisions,
                            remaining = (films.size - decisions).toLong(),
                            back = {},
                            action = {},
                            open = { fail("Unexpected detail") },
                            choose = { movie, _, _ ->
                                assertEquals(15L, movie.id)
                                votes++
                                decisions++
                            },
                            loadAd = {
                                DisposableEffect(Unit) {
                                    loads++
                                    onDispose {}
                                }
                                ad
                            },
                        )
                    }
                }
            }
        }

        val slot = compose.onNodeWithTag("swipe-ad")
        val deck = compose.onNodeWithTag("swipe-deck")
        val buttons = listOf(R.string.will_watch, R.string.wont_watch, R.string.watched, R.string.decide_later)
        for ((index, button) in buttons.withIndex()) {
            compose.runOnIdle {
                run = index
                decisions = 0
            }
            compose.runOnIdle {
                assertEquals(index + 1, loads)
                assertEquals(index, binds)
                decisions = 14
            }
            compose.onNodeWithText("Film 15").assertIsDisplayed()
            val control = compose.onNodeWithContentDescription(activity.getString(button))
            val bounds = control.fetchSemanticsNode().boundsInRoot
            deck.performTouchInput {
                down(center)
                moveTo(center.copy(x = width * .85f), delayMillis = 120)
            }
            compose.waitUntil(5_000) { binds == index + 1 }
            compose.runOnIdle { assertEquals(14, decisions) }
            deck.performTouchInput { up() }
            slot.assertIsDisplayed()
            compose.runOnIdle { assertEquals(index + 1, binds) }
            assertEquals(bounds, control.fetchSemanticsNode().boundsInRoot)
            control.performClick()
            slot.assertDoesNotExist()
            compose.onNodeWithText("Film 16").assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(index + 1, votes)
                assertEquals(15, decisions)
            }
        }
    }

    @Test
    fun unavailableOrLateAdCannotReplaceAFilm() {
        val activity = compose.activity
        var decisions by mutableIntStateOf(15)
        var enabled by mutableStateOf(false)
        var ready by mutableStateOf(false)
        var empty by mutableStateOf(false)
        var loads = 0
        val ad: DeckAd = { Text("Late Ad") }
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    SwipeScreen(
                        title = "Deck", subtitle = null, cards = if (empty) emptyList() else listOf(film),
                        type = ContentType.FILM, status = RequestStatus.Success, premium = false,
                        adsEnabled = enabled, decisions = decisions,
                        back = {}, open = {}, choose = { _, _, _ -> fail() }, action = {},
                        loadAd = {
                            DisposableEffect(Unit) {
                                loads++
                                onDispose {}
                            }
                            if (ready) ad else null
                        },
                    )
                }
            }
        }
        val slot = compose.onNodeWithTag("swipe-ad")
        slot.assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(0, loads)
            decisions = 10
            enabled = true
        }
        compose.runOnIdle { decisions = 15 }
        compose.runOnIdle { ready = true }
        slot.assertDoesNotExist()
        compose.onNodeWithText("Title").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(1, loads)
            empty = true
            decisions = 30
        }
        slot.assertDoesNotExist()
        compose.runOnIdle { empty = false }
        slot.assertIsDisplayed()
        compose.runOnIdle { enabled = false }
        slot.assertDoesNotExist()
    }

    @Test
    fun nativeCardRegistersImpressionAndSwipeDoesNotClick() {
        val arguments = InstrumentationRegistry.getArguments()
        Assume.assumeTrue(arguments.getString("nativeDemo") == "true")
        assertEquals("demo-native-content-yandex", BuildConfig.NATIVE_ID)
        val activity = compose.activity
        val loaded = AtomicBoolean()
        val shown = AtomicBoolean()
        val clicked = AtomicBoolean()
        val listener = object : NativeAdEventListener {
            override fun onAdClicked() = clicked.set(true)
            override fun onImpression(impressionData: ImpressionData?) = shown.set(true)
        }
        val narrow = arguments.getString("narrow") == "true"
        var decisions by mutableIntStateOf(0)
        val films = List(25) { film.copy(id = it + 1L, title = "Film ${it + 1}") }
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    Column(
                        modifier = (if (narrow) Modifier.size(320.dp, 640.dp) else Modifier.fillMaxSize())
                            .background(AppTheme.colors.background)
                            .navigationBarsPadding(),
                    ) {
                        Box(Modifier.weight(1f)) {
                            SwipeScreen(
                                title = "Кино на вечер",
                                subtitle = "${decisions + 1} из ${films.size}",
                                cards = films.drop(decisions).take(3),
                                type = ContentType.FILM,
                                status = RequestStatus.Success,
                                premium = false,
                                adsEnabled = true,
                                decisions = decisions,
                                back = {},
                                open = { fail() },
                                choose = { movie, _, _ ->
                                    assertEquals(films[decisions].id, movie.id)
                                    decisions++
                                },
                                action = {},
                                loadAd = {
                                    val ad = rememberNativeDeckAd(listener)
                                    SideEffect { if (ad != null) loaded.set(true) }
                                    ad
                                },
                            )
                        }
                        StickyBanner()
                    }
                }
            }
        }
        val slot = compose.onNodeWithTag("swipe-ad")
        val deck = compose.onNodeWithTag("swipe-deck")
        repeat(15) { index ->
            slot.assertDoesNotExist()
            compose.onNodeWithText("Film ${index + 1}").assertIsDisplayed()
            if (index == 14) {
                compose.waitUntil(60_000) { loaded.get() }
                assertFalse(shown.get())
            }
            deck.performTouchInput { swipeRight() }
        }
        slot.assertIsDisplayed()
        compose.waitUntil(25_000) { shown.get() }
        if (arguments.getString("capture") == "true") {
            // The SDK callback can precede the first rendered frame on the emulator.
            val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
            automation.waitForIdle(500, 5_000)
            val screenshot = automation.takeScreenshot()
            activity.cacheDir.resolve(if (narrow) "narrow.png" else "ad.png").outputStream().use {
                screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            screenshot.recycle()
        }
        slot.performTouchInput { swipeLeft() }
        slot.assertDoesNotExist()
        compose.onNodeWithText("Film 16").assertIsDisplayed()
        assertFalse(clicked.get())
        compose.runOnIdle { assertEquals(15, decisions) }
    }
}
