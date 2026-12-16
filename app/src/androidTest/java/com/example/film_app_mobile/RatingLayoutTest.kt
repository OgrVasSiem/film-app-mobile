package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.components.RatingStarsDialog
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.feature.auth.components.WelcomeContent
import com.example.film_app_mobile.feature.folder.components.FolderFilmCard
import com.example.film_app_mobile.feature.onboarding.components.StepHint
import com.example.film_app_mobile.feature.onboarding.state.SwipeHint
import com.example.film_app_mobile.presentation.RequestStatus
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RatingLayoutTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun show(content: @Composable () -> Unit) {
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent { AppTheme(content = content) }
        }
    }

    @Test
    fun welcomeCenteredWhenItFits() {
        val activity = compose.activity
        show {
            Box(Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.safeDrawing).testTag("screen")) {
                WelcomeContent(Modifier, RequestStatus.Idle, {}, {})
            }
        }
        val screen = compose.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
        val first = compose.onNodeWithText(activity.getString(R.string.app_name)).fetchSemanticsNode().boundsInRoot
        val last = compose.onNodeWithText(activity.getString(R.string.welcome_profile_note))
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(screen.center.y, (first.top + last.bottom) / 2f, 2f)
        assertEquals(screen.center.x, first.center.x, 2f)
    }

    @Test
    fun hintKeepsCarouselBoundsAcrossStepsAndWrongGestures() {
        val step = mutableIntStateOf(0)
        val wrong = mutableStateOf(false)
        val scale = mutableFloatStateOf(1f)
        val activity = compose.activity
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.floatValue)) {
                Column(Modifier.width(300.dp).fillMaxHeight()) {
                    Spacer(Modifier.fillMaxWidth().weight(1f).testTag("carousel"))
                    StepHint(step.intValue, wrong.value)
                }
            }
        }
        for (fontScale in listOf(1f, 1.35f)) {
            compose.runOnIdle { scale.floatValue = fontScale }
            val carousel = compose.onNodeWithTag("carousel")
            val initial = carousel.fetchSemanticsNode().boundsInRoot
            for (hint in SwipeHint.entries) {
                for (error in listOf(false, true)) {
                    compose.runOnIdle {
                        step.intValue = hint.ordinal
                        wrong.value = error
                    }
                    val message = if (error) R.string.onboarding_wrong else hint.text
                    compose.onNodeWithText(activity.getString(message)).assertIsDisplayed()
                    assertEquals(initial, carousel.fetchSemanticsNode().boundsInRoot)
                }
            }
        }
    }

    @Test
    fun compactStarsShowPersonalRatingAndOpenEditor() {
        val activity = compose.activity
        var opened = false
        show {
            Box(Modifier.width(300.dp)) {
                FolderFilmCard(
                    film = FilmDto(1, "Тест", "", null, 2026, null, emptyList(), 95, emptyList(), viewerRating = 7),
                    type = ContentType.FILM,
                    status = "WATCHED",
                    busy = false,
                    open = false,
                    onOpenChange = {},
                    details = {},
                    onRateClick = { opened = true },
                    choose = {},
                )
            }
        }
        compose.onNodeWithContentDescription(activity.getString(R.string.rating_out_of_ten, 7))
            .assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun allHalfStarsCanBeTappedAndSaved() {
        val activity = compose.activity
        var saved: Int? = null
        show {
            RatingStarsDialog("Тест", null, save = { saved = it }, dismiss = {})
        }
        val stars = compose.onNodeWithTag("rating-stars")
        for (score in 1..10) {
            stars.performTouchInput { click(Offset(width * (score - .5f) / 10f, center.y)) }
            compose.onNodeWithText(activity.getString(R.string.rating_out_of_ten, score)).assertIsDisplayed()
            if (score == 7 || score == 9) {
                val pixels = stars.captureToImage().toPixelMap()
                for (zone in 0 until 10) {
                    val x = (zone / 2 + if (zone % 2 == 0) .38f else .62f) / 5f
                    val pixel = pixels[(pixels.width * x).toInt(), pixels.height / 2]
                    assertEquals("score=$score zone=$zone color=$pixel", (zone < score), (pixel.red > .85f))
                }
            }
        }
        stars.performTouchInput { click(Offset(width * .95f, center.y)) }
        compose.onNodeWithText(activity.getString(R.string.rating_empty)).assertIsDisplayed()
        stars.performTouchInput { click(Offset(width * .85f, center.y)) }
        compose.onNodeWithText(activity.getString(R.string.save)).performClick()
        compose.runOnIdle { assertEquals(9, saved) }
    }
}
