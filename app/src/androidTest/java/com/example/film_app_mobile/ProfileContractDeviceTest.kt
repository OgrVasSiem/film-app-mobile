package com.example.film_app_mobile

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.dataStore.ThemeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.repository.*
import com.example.film_app_mobile.data.session.*
import com.example.film_app_mobile.feature.auth.*
import com.example.film_app_mobile.feature.settings.*
import com.example.film_app_mobile.feature.profile.*
import com.example.film_app_mobile.feature.settings.state.SettingsDialog
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class ProfileContractDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun updateProfileOnDev() {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("liveAccount") == "true")
        val app = compose.activity
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val api = stack.retrofit.create(ProfileApi::class.java)
        val authApi = stack.retrofit.create(AuthApi::class.java)
        val account = AccountSession(app, api, UUID.randomUUID().toString())
        val profiles = ProfileRepository(account, api)
        val sections = SectionRepository(account, stack)
        val auth = AuthRepository(account, authApi)
        val profileVm = ProfileViewModel(profiles, auth, sections, com.example.film_app_mobile.core.dataStore.ContentTypeDataStore(app, account))
        val vm = SettingsViewModel(profiles, ThemeDataStore(app))
        val temporary = runBlocking { authApi.start() }
        val login = "profile-" + UUID.randomUUID().toString().take(8)
        val first = " validPass1 "
        val second = " nextPass22 "
        fun input(label: Int, text: String) {
            compose.onNodeWithContentDescription(app.getString(label)).performScrollTo().performTextReplacement(text)
        }
        fun press(label: Int) {
            val node = compose.onAllNodesWithText(app.getString(label)).onLast()
            node.assertIsEnabled()
            node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        }
        try {
            runBlocking {
                account.start(temporary)
                assertTrue(profiles.fresh().loginChangeRequired)
                assertEquals(
                    409,
                    (runCatching { api.protect(account.auth, mapOf("password" to first)) }
                            .exceptionOrNull() as retrofit2.HttpException)
                        .code(),
                )
                // A rejected password must leave the successful rename committed.
                assertTrue(runCatching { profiles.protect(login, "invalid") }.isFailure)
                assertEquals(login, profiles.fresh().login)
                assertFalse(profiles.fresh().loginChangeRequired)
            }
            compose.runOnUiThread { app.setContent { AppTheme { ProfileRoute(profileVm) } } }
            compose.waitUntil(10000) { profileVm.viewState.value.totals.size == 2 }
            val selection = com.example.film_app_mobile.core.dataStore.ContentTypeDataStore(app, account)
            var folder: com.example.film_app_mobile.core.models.LibraryFolder? = null
            compose.runOnUiThread {
                app.setContent { AppTheme { ProfileRoute(profileVm, openFolder = { folder = it }) } }
            }
            for ((index, type) in ContentType.entries.withIndex()) {
                compose.onAllNodesWithText(app.getString(R.string.watched))[index]
                    .performScrollTo().performClick()
                compose.waitUntil(5000) { folder != null }
                assertEquals(com.example.film_app_mobile.core.models.LibraryFolder.WATCHED, folder)
                assertEquals(type, runBlocking { selection.selection.first() })
                folder = null
            }
            compose.runOnIdle { profileVm.showProtection() }
            input(R.string.password, first)
            input(R.string.repeat_password, first)
            press(R.string.protection_submit)
            compose.waitUntil(10000) {
                profileVm.viewState.value.profile?.passwordProtected == true &&
                    !profileVm.viewState.value.protecting
            }
            compose.runOnUiThread { app.setContent { AppTheme { SettingsRoute(vm) } } }
            val contender = runBlocking { authApi.start() }
            try {
                val contested = login + "-taken"
                compose.runOnIdle { vm.showDialog(SettingsDialog.Rename) }
                compose.onNodeWithText(app.getString(R.string.rename_unchanged)).assertIsDisplayed()
                compose.onNode(hasSetTextAction()).performTextReplacement(contested)
                compose.waitUntil(10000) { vm.viewState.value.loginAvailable }
                runBlocking { api.rename("Bearer " + contender.token, mapOf("login" to contested)) }
                press(R.string.save_changes)
                compose.waitUntil(10000) {
                    vm.viewState.value.loginFeedback == R.string.login_taken
                }
                compose.onNodeWithText(app.getString(R.string.login_taken)).assertIsDisplayed()
                compose.runOnIdle { vm.closeDialog() }
            } finally {
                runBlocking { api.delete("Bearer " + contender.token, mapOf("confirmed" to true)) }
            }
            for (suffix in listOf("a", "b")) {
                compose.runOnIdle { vm.showDialog(SettingsDialog.Rename) }
                compose
                    .onNode(hasSetTextAction())
                    .performTextReplacement((login + suffix).uppercase())
                compose.waitUntil(10000) { vm.viewState.value.loginAvailable }
                press(R.string.save_changes)
                compose.waitUntil(10000) {
                    vm.viewState.value.profile?.login == login + suffix &&
                        vm.viewState.value.dialog == null
                }
            }
            compose.runOnIdle { vm.showDialog(SettingsDialog.Password) }
            input(R.string.current_password, "старый".repeat(6))
            val nextField = compose.onNodeWithContentDescription(app.getString(R.string.new_password))
            nextField.performClick()
            input(R.string.new_password, "a")
            nextField.assert(SemanticsMatcher.keyNotDefined(androidx.compose.ui.semantics.SemanticsProperties.Error))
            compose.onNodeWithContentDescription(app.getString(R.string.current_password)).performClick()
            nextField.assert(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Error))
            input(R.string.new_password, second)
            press(R.string.change_password)
            compose.waitUntil(10000) { vm.request.status.error == R.string.invalid_current }
            compose.onNodeWithText(app.getString(R.string.invalid_current)).assertIsDisplayed()
            input(R.string.current_password, first)
            press(R.string.change_password)
            compose.waitUntil(10000) { vm.viewState.value.dialog == null }
            val authVm = AuthViewModel(auth)
            runBlocking { auth.logout() }
            compose.runOnUiThread {
                authVm.showLogin(true)
                app.setContent { AppTheme { AuthRoute(authVm) } }
            }
            input(R.string.username, login + "b")
            input(R.string.password, first)
            press(R.string.login_action)
            compose.waitUntil(10000) { authVm.request.status.error == R.string.invalid_credentials }
            compose.onNodeWithText(app.getString(R.string.invalid_credentials)).assertIsDisplayed()
            input(R.string.password, second)
            press(R.string.login_action)
            compose.waitUntil(10000) { account.signedIn }
            runBlocking {
                for (type in ContentType.entries) {
                    val pack =
                        sections.catalog(type).packs.firstOrNull {
                            !it.locked && it.availableCount > 0
                        } ?: continue
                    val films =
                        sections
                            .page(type, "packs/" + pack.id + "/films/page", null, null)
                            .items
                            .take(3)
                    for (film in films) sections.decide(type, film.id, "WILL_WATCH")
                    assertEquals(
                        films.size.toLong(),
                        sections.overview(type).sections.getValue("WILL_WATCH").totalCount,
                    )
                    val sectionApi = stack.retrofit.create(SectionApi::class.java)
                    for (order in listOf("ADDED_ASC", "ADDED_DESC")) {
                        val expected = if (order == "ADDED_ASC") films else films.reversed()
                        var cursor: String? = null
                        val ids = mutableListOf<Long>()
                        do {
                            val page =
                                sectionApi.page(
                                    type.apiKey + "/library/page",
                                    account.auth,
                                    1,
                                    cursor,
                                    "WILL_WATCH",
                                    null,
                                    order,
                                )
                            ids.addAll(page.items.map { it.id })
                            cursor = page.nextCursor
                        } while (cursor != null && ids.size <= films.size)
                        assertEquals(expected.map { it.id }, ids)
                    }
                    val genre = films.first().genres.first()
                    for (sort in listOf("ADDED_ASC", "ADDED_DESC", "YEAR_ASC", "YEAR_DESC")) {
                        val page =
                            sections.page(
                                type,
                                "library/page",
                                "WILL_WATCH",
                                null,
                                genre = genre,
                                sort = sort,
                            )
                        assertTrue(page.items.isNotEmpty() && page.items.all { genre in it.genres })
                    }
                }
            }
        } finally {
            runBlocking {
                val bearer = if (account.signedIn) account.auth else "Bearer " + temporary.token
                try {
                    api.delete(bearer, mapOf("confirmed" to true))
                } finally {
                    account.endSession()
                }
            }
        }
    }
}
