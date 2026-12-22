package com.example.film_app_mobile

import com.example.film_app_mobile.core.models.SessionMode

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.dataStore.ThemeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.*
import com.example.film_app_mobile.data.session.*
import com.example.film_app_mobile.feature.auth.*
import com.example.film_app_mobile.feature.settings.*
import com.example.film_app_mobile.feature.profile.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.*
import org.junit.Assert.*

class GuestLogoutTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun unprotectedProfileCanOnlyBeDeleted() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val ns = UUID.randomUUID().toString()
        try {
            MockWebServer().use { server ->
                server.start()
                val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
                val network = stack.retrofit
                val api = network.create(ProfileApi::class.java)
                val session = AccountSession(app, api, ns)
                val auth = AuthRepository(session, network.create(AuthApi::class.java))
                val settingsVm = SettingsViewModel(ProfileRepository(session, api), ThemeDataStore(app))
                val profile =
                    ProfileViewModel(
                        ProfileRepository(session, api),
                        auth,

                        com.example.film_app_mobile.data.repository.SectionRepository(
                            session,
                            stack,
                        ),
                        com.example.film_app_mobile.core.dataStore.ContentTypeDataStore(app, session),
                    )
                val authVm = AuthViewModel(auth)
                runBlocking {
                    session.start(
                        SessionDto(
                            UUID.randomUUID().toString(),
                            ProfileDto(1, "demo", false, true, false, 0),
                        )
                    )
                }
                server.enqueue(
                    MockResponse.Builder()
                        .body(
                            """{"id":1,"login":"demo","premium":false,"adsEnabled":true,"passwordProtected":false,"streakDays":0}"""
                        )
                        .build()
                )
                repeat(2) {
                    server.enqueue(MockResponse.Builder().body("""{"sections":{}}""").build())
                }
                compose.activityRule.scenario.onActivity { activity ->
                    activity.setContent {
                        AppTheme {
                            var settings by remember { mutableStateOf(false) }
                            when {
                                session.session.collectAsState().value == SessionMode.Guest ->
                                    AuthRoute(authVm)
                                settings -> SettingsRoute(settingsVm, back = { settings = false })
                                else -> ProfileRoute(profile, openSettings = { settings = true })
                            }
                        }
                    }
                }
                fun click(id: Int) =
                    compose.onAllNodesWithText(app.getString(id)).onLast().performClick()
                compose.waitUntil(10000) {
                    profile.viewState.value.profile != null && !profile.request.status.busy
                }
                compose.onNodeWithText(app.getString(R.string.logout)).assertDoesNotExist()
                assertTrue(
                    runCatching { runBlocking { auth.logout() } }.exceptionOrNull()
                        is com.example.film_app_mobile.data.error.RequestFailure
                )
                assertTrue(session.signedIn)
                assertEquals(3, server.requestCount)
                compose.onNodeWithContentDescription(app.getString(R.string.settings)).performClick()
                click(R.string.rename_login)
                compose.onNodeWithText(app.getString(R.string.new_login)).assertIsDisplayed()
                click(R.string.cancel)
                compose.onNodeWithText(app.getString(R.string.delete_account)).performScrollTo()
                click(R.string.delete_account)
                compose.onNodeWithText(app.getString(R.string.delete_warning)).assertExists()
                click(R.string.cancel)
                assertTrue(session.signedIn)
            }
        } finally {
            app.getSharedPreferences("film_session" + ns, 0).edit().clear().commit()
        }
    }
}
