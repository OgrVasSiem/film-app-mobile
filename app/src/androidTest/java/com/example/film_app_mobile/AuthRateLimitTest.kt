package com.example.film_app_mobile

import com.example.film_app_mobile.core.models.SessionMode

import androidx.activity.compose.setContent
import com.example.film_app_mobile.core.resources.russianQuantity
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.AuthRepository
import com.example.film_app_mobile.data.session.*
import com.example.film_app_mobile.feature.auth.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.*
import org.junit.Assert.*

/** 429 on auth endpoints must keep the session and show the Retry-After wait, without auto-retry. */
class AuthRateLimitTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun rateLimit(retryAfter: String? = null) =
        MockResponse.Builder()
            .code(429)
            .apply { if (retryAfter != null) addHeader("Retry-After", retryAfter) }
            .body("""{"code":"RATE_LIMITED","message":"Too many requests"}""")
            .build()

    @Test
    fun russianFormsInBothLocales() {
        for (language in listOf("ru", "en")) {
            val config = android.content.res.Configuration(app.resources.configuration)
            config.setLocale(java.util.Locale.forLanguageTag(language))
            val context = app.createConfigurationContext(config)
            for ((days, expected) in mapOf(1 to "1 день", 3 to "3 дня", 12 to "12 дней", 22 to "22 дня")) {
                assertEquals(expected, context.russianQuantity(R.plurals.profile_days, days))
            }
            assertEquals("10 минут", context.russianQuantity(R.plurals.rate_limit_minutes, 10))
        }
    }

    @Test
    fun startRateLimitKeepsGuestAndShowsWait() {
        val ns = UUID.randomUUID().toString()
        try {
            MockWebServer().use { server ->
                server.start()
                val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
                val session = AccountSession(app, stack.retrofit.create(ProfileApi::class.java), ns)
                val authVm = AuthViewModel(AuthRepository(session, stack.retrofit.create(AuthApi::class.java)))
                server.enqueue(rateLimit("30"))
                compose.activityRule.scenario.onActivity { activity ->
                    activity.setContent {
                        AppTheme {
                            if (session.session.collectAsState().value == SessionMode.Guest)
                                AuthRoute(authVm)
                        }
                    }
                }
                compose.waitUntil(10000) {
                    compose.onAllNodesWithText(app.getString(R.string.account_start))
                        .fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithText(app.getString(R.string.account_start)).performClick()
                val expected = app.getString(R.string.rate_limited, "30 секунд")
                compose.waitUntil(10000) {
                    compose.onAllNodesWithText(expected).fetchSemanticsNodes().isNotEmpty()
                }
                assertEquals(SessionMode.Guest, session.session.value)
                assertFalse(session.signedIn)
                Thread.sleep(1000)
                assertEquals(1, server.requestCount)
            }
        } finally {
            app.getSharedPreferences("film_session$ns", 0).edit().clear().commit()
        }
    }

    @Test
    fun loginRateLimitKeepsExistingSession() {
        val ns = UUID.randomUUID().toString()
        try {
            MockWebServer().use { server ->
                server.start()
                val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
                val session = AccountSession(app, stack.retrofit.create(ProfileApi::class.java), ns)
                val auth = AuthRepository(session, stack.retrofit.create(AuthApi::class.java))
                val token = UUID.randomUUID().toString()
                runBlocking {
                    session.start(SessionDto(token, ProfileDto(1, "demo", false, true, true, 0)))
                }
                server.enqueue(rateLimit("600"))
                val failure =
                    runCatching { runBlocking { auth.signIn("demo", "wrong-password") } }
                        .exceptionOrNull()
                assertTrue(failure is RequestFailure)
                assertEquals(app.getString(R.string.rate_limited, "10 минут"), (failure as RequestFailure).text)
                assertTrue(session.signedIn)
                assertEquals(SessionMode.Server, session.session.value)
                assertEquals("Bearer $token", session.auth)
                assertEquals(1, server.requestCount)
            }
        } finally {
            app.getSharedPreferences("film_session$ns", 0).edit().clear().commit()
        }
    }

    @Test
    fun rateLimitWithoutRetryAfterShowsGenericMessage() {
        val ns = UUID.randomUUID().toString()
        try {
            MockWebServer().use { server ->
                server.start()
                val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
                val session = AccountSession(app, stack.retrofit.create(ProfileApi::class.java), ns)
                val auth = AuthRepository(session, stack.retrofit.create(AuthApi::class.java))
                server.enqueue(rateLimit())
                val failure =
                    runCatching { runBlocking { auth.begin() } }.exceptionOrNull()
                assertTrue(failure is RequestFailure)
                assertEquals(R.string.rate_limited_generic, (failure as RequestFailure).messageId)
                assertNull(failure.text)
                assertEquals(SessionMode.Guest, session.session.value)
                assertEquals(1, server.requestCount)
            }
        } finally {
            app.getSharedPreferences("film_session$ns", 0).edit().clear().commit()
        }
    }

    @Test
    fun wrongPasswordBurstThenCorrectPasswordSucceeds() {
        val ns = UUID.randomUUID().toString()
        try {
            MockWebServer().use { server ->
                server.start()
                val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
                val session = AccountSession(app, stack.retrofit.create(ProfileApi::class.java), ns)
                val auth = AuthRepository(session, stack.retrofit.create(AuthApi::class.java))
                repeat(10) {
                    server.enqueue(
                        MockResponse.Builder()
                            .code(401)
                            .body("""{"code":"INVALID_CREDENTIALS","message":"Invalid login or password"}""")
                            .build()
                    )
                }
                server.enqueue(rateLimit("600"))
                server.enqueue(
                    MockResponse.Builder()
                        .body(
                            """{"token":"fresh-token","account":{"id":1,"login":"demo","premium":false,"adsEnabled":true,"passwordProtected":true,"streakDays":0}}"""
                        )
                        .build()
                )
                runBlocking {
                    repeat(10) {
                        val failure =
                            runCatching { auth.signIn("demo", "wrong-password") }.exceptionOrNull()
                        assertTrue(failure is RequestFailure)
                        assertEquals(
                            R.string.invalid_credentials,
                            (failure as RequestFailure).messageId,
                        )
                    }
                    val limited =
                        runCatching { auth.signIn("demo", "wrong-password") }.exceptionOrNull()
                    assertTrue(limited is RequestFailure)
                    assertEquals(R.string.rate_limited_generic, (limited as RequestFailure).messageId)
                    assertEquals(app.getString(R.string.rate_limited, "10 минут"), limited.text)
                    assertFalse(session.signedIn)
                    auth.signIn("demo", "correct-password")
                }
                assertTrue(session.signedIn)
                assertEquals(SessionMode.Server, session.session.value)
                assertEquals("Bearer fresh-token", session.auth)
                assertEquals(12, server.requestCount)
            }
        } finally {
            app.getSharedPreferences("film_session$ns", 0).edit().clear().commit()
        }
    }
}
