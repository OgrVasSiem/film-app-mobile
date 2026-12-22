package com.example.film_app_mobile

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.CatalogSection
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.JointGroup
import com.example.film_app_mobile.feature.home.components.ForYouSkeleton
import com.example.film_app_mobile.feature.home.components.SectionsForYou
import com.example.film_app_mobile.feature.library.components.JointMatches
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RecommendationBlocksTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val args = InstrumentationRegistry.getArguments()
    private val posters = args.getString("posters")?.split(",").orEmpty()
    private val cards = listOf("Ночной город", "Тёплый вечер", "Компания друзей", "Дорога домой").mapIndexed { i, title ->
        Film(i + 1L, title, "", posters.getOrNull(i + 3), 2026, null, emptyList(), 90, emptyList())
    }
    private val groups = listOf(
        JointGroup("a", "PAIR", listOf("Анна"), listOf(2L, 4L)),
        JointGroup("b", "PAIR", listOf("Максим"), listOf(1L)),
        JointGroup("c", "COMPANY", listOf("Катя", "Дима", "Лена", "Олег", "Алекс"), listOf(3L)),
        JointGroup("d", "PAIR", listOf("Катя"), listOf(2L)),
        JointGroup("e", "LOCAL", listOf("Друзья"), listOf(4L)),
    )

    private fun render(content: @Composable ColumnScope.() -> Unit) {
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent {
                AppTheme {
                    CompositionLocalProvider(LocalDensity provides Density(2f)) {
                        Column(
                            Modifier.width((args.getString("width")?.toIntOrNull() ?: 390).dp)
                                .testTag("blocks")
                                .background(AppTheme.colors.background)
                                .padding(horizontal = 12.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            content = content,
                        )
                    }
                }
            }
        }
    }

    private fun capture(name: String) {
        if (args.getString("capture") != "true") return
        compose.waitForIdle()
        val image = compose.onNodeWithTag("blocks").captureToImage().asAndroidBitmap()
        compose.activity.cacheDir.resolve("$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun newUserDeckAndRewardHaveSeparateActions() {
        var opened = 0
        var watched = 0
        val end = (Clock.System.now() + 272.seconds).toString()
        val ready = CatalogSection("FOR_YOU", "READY", 12)
        val modifier = Modifier.padding(horizontal = 4.dp)
        render {
            SectionsForYou(emptyList(), CatalogSection("FOR_YOU", "NEEDS_SELECTION", 0), { opened++ }, modifier)
            SectionsForYou(posters.take(3), ready, { opened++ }, modifier)
            SectionsForYou(
                emptyList(), CatalogSection("FOR_YOU", "EXHAUSTED", 0, end), { fail() },
                modifier, rewardAvailable = true, reward = { watched++ },
            )
            SectionsForYou(posters.take(3), ready, { opened++ }, modifier, premium = true)
            ForYouSkeleton(modifier)
        }
        compose.onNodeWithText("Осталось 12 фильмов").assertIsDisplayed()
        compose.onNodeWithText("Начать знакомство").performClick()
        compose.onNodeWithText("Смотреть подборку").performClick()
        compose.onNodeWithText("Продолжить выбор").performClick()
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("Смотреть рекламу", useUnmergedTree = true).performSemanticsAction(
            androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult
        ) { it(layouts) }
        assertEquals(1, layouts.single().lineCount)
        compose.onNodeWithText("Смотреть рекламу").performClick()
        compose.runOnIdle {
            assertEquals(3, opened)
            assertEquals(1, watched)
        }
        capture("personal")
    }

    @Test
    fun participantsFilterCardsAndOpenCorrectSelection() {
        var selected by mutableStateOf<String?>(null)
        var opened: String? = null
        var started = false
        render {
            JointMatches(
                groups = mapOf(ContentType.FILM to cards),
                filters = groups, selected = selected, select = { selected = it },
                clear = {}, openFolder = { opened = selected },
            )
            JointMatches(
                groups = mapOf(ContentType.FILM to emptyList()),
                start = { started = true }, openFolder = {},
            )
        }
        compose.onNodeWithText("Все 4").assertIsDisplayed()
        capture("everyone")
        compose.onNodeWithText("Анна").performClick()
        compose.onNodeWithText("Ночной город").assertDoesNotExist()
        compose.onNodeWithText("Дорога домой").assertIsDisplayed()
        compose.onNodeWithText("Все 2").performClick()
        compose.runOnIdle { assertEquals("a", opened) }
        capture("together")
        compose.onNodeWithText("Все").performClick()
        compose.onNodeWithText("Все 4").assertIsDisplayed()
        compose.onNodeWithText("Выбрать кино вместе").performClick()
        compose.runOnIdle { assertTrue(started) }
        compose.onNodeWithText("Друзья").performScrollTo().performClick()
        compose.onNodeWithText("Все 1").assertIsDisplayed()
    }
}
