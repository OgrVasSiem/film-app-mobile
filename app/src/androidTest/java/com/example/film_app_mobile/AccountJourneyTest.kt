package com.example.film_app_mobile

import com.example.film_app_mobile.core.models.SessionMode

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.dataStore.ThemeDataStore
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.mapper.*
import com.example.film_app_mobile.data.repository.*
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.*
import com.example.film_app_mobile.feature.auth.*
import com.example.film_app_mobile.feature.premium.PremiumRoute
import com.example.film_app_mobile.feature.premium.PremiumViewModel
import com.example.film_app_mobile.feature.settings.*
import com.example.film_app_mobile.feature.profile.*
import java.io.File
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

/** Opt-in live integration journey, run create / restore / secondDevice / delete in order. */
class AccountJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private lateinit var account: AccountSession
    private lateinit var auth: AuthRepository
    private lateinit var profiles: ProfileRepository
    private lateinit var settingsVm: SettingsViewModel
    private lateinit var profileVm: ProfileViewModel
    private val stack by lazy { NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true)) }
    private val network
        get() = stack.retrofit

    private val profileApi by lazy { network.create(ProfileApi::class.java) }
    private val authApi by lazy { network.create(AuthApi::class.java) }
    private val sectionApi by lazy { network.create(SectionApi::class.java) }
    private val fixture
        get() = File(context.noBackupFilesDir, "account-journey")

    private val namespace = "-account-ui-test"

    @Before
    fun setup() {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("liveAccount") == "true")
        account = AccountSession(context, profileApi, namespace)
        auth = AuthRepository(account, authApi)
        profiles = ProfileRepository(account, profileApi)
        settingsVm = SettingsViewModel(profiles, ThemeDataStore(context))
        profileVm =
            ProfileViewModel(
                profiles,
                auth,

                SectionRepository(account, stack),
                com.example.film_app_mobile.core.dataStore.ContentTypeDataStore(context, account),
            )
    }

    private fun render(premium: Boolean = false) {
        val authVm = AuthViewModel(auth)
        val premiumVm =
            if (premium)
                PremiumViewModel(
                    profiles,
                    androidx.lifecycle.SavedStateHandle(),
                    object : com.example.film_app_mobile.data.billing.RuStoreBilling(compose.activity) {
                        override val configured = false
                    },
                )
            else null
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                AppTheme {
                    val mode by account.session.collectAsState()
                    var settings by remember { mutableStateOf(false) }
                    when {
                        mode == SessionMode.Guest -> AuthRoute(authVm)
                        premiumVm != null -> PremiumRoute(back = {}, viewModel = premiumVm)
                        settings -> SettingsRoute(settingsVm, back = { settings = false })
                        else -> ProfileRoute(profileVm, openSettings = { settings = true })
                    }
                }
            }
        }
    }

    private fun label(id: Int) = context.getString(id)

    private fun waitFor(id: Int) {
        compose.waitUntil(15000) {
            compose.onAllNodesWithText(label(id)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun click(id: Int) {
        waitFor(id)
        compose.onAllNodesWithText(label(id)).onLast().assertIsEnabled()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    }

    private fun input(id: Int, text: String) =
        compose.onNodeWithContentDescription(label(id)).performTextReplacement(text)

    @Test
    fun create() {
        check(account.session.value == SessionMode.Guest && !fixture.exists())
        render()
        click(R.string.account_start)
        waitFor(R.string.protect_profile)
        val initial = runBlocking { profiles.fresh() }
        assertFalse(initial.passwordProtected)
        compose.onNodeWithText(label(R.string.logout)).assertDoesNotExist()
        val other = runBlocking { authApi.start() }
        try {
            click(R.string.protect_profile)
            input(R.string.username, other.account.login)
            waitFor(R.string.login_taken)
            compose.onNodeWithText(label(R.string.protection_submit)).assertIsNotEnabled()
            compose.onNodeWithContentDescription(label(R.string.dismiss_sheet_icon)).performClick()
        } finally {
            runBlocking { profileApi.delete("Bearer " + other.token, mapOf("confirmed" to true)) }
        }
        val film = runBlocking {
            val pack = sectionApi.catalog("films", account.auth).body()!!.packs.first { !it.locked }
            sectionApi
                .page("films/packs/${pack.id}/films/page", account.auth, 10, null, null)
                .items
                .first()
                .ui()
        }
        val decisions = SectionRepository(account, stack)
        val saved = kotlinx.coroutines.CompletableDeferred<Unit>()
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                AppTheme {
                    val scope = rememberCoroutineScope()
                    com.example.film_app_mobile.components.deck.DeckCarousel(
                        listOf(film),
                        com.example.film_app_mobile.presentation.RequestStatus.Success,
                        androidx.compose.ui.Modifier.fillMaxSize().testTag("journey-card"),
                    ) { movie, status, _ ->
                        scope.launch {
                            runCatching {
                                    decisions.decide(
                                        com.example.film_app_mobile.core.models.ContentType.FILM,
                                        movie.id,
                                        status,
                                    )
                                }
                                .onSuccess { saved.complete(Unit) }
                                .onFailure { saved.completeExceptionally(it) }
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("journey-card").performTouchInput { swipeRight() }
        compose.waitUntil(15000) { saved.isCompleted }
        runBlocking { saved.await() }
        val password = "A2" + UUID.randomUUID().toString().take(18)
        render(premium = true)
        click(R.string.buy_premium)
        waitFor(R.string.protect_purchase)
        val newLogin = "journey-" + UUID.randomUUID().toString().take(12)
        input(R.string.username, newLogin.uppercase())
        waitFor(R.string.login_free)
        input(R.string.password, password)
        input(R.string.repeat_password, password)
        click(R.string.protection_submit)
        waitFor(R.string.no_checkout)
        val updated = runBlocking { profiles.fresh() }
        assertTrue(updated.passwordProtected && !updated.premium)
        assertEquals(newLogin, updated.login)
        fixture.writeText(listOf(newLogin, password, film.id.toString()).joinToString("\n"))
    }

    @Test
    fun restore() = runBlocking {
        check(account.session.value == SessionMode.Restoring)
        account.restore()
        assertEquals(SessionMode.Server, account.session.value)
        val data = fixture.readLines()
        assertTrue(profiles.fresh().login == data[0])
        assertTrue(
            sectionApi.page("films/library/page", account.auth, 10, null, "WILL_WATCH").items.any {
                it.id == data[2].toLong()
            }
        )
    }

    @Test
    fun secondDevice() {
        runBlocking { account.endSession() }
        check(account.session.value == SessionMode.Guest)
        val data = fixture.readLines()
        render()
        click(R.string.existing_account)
        input(R.string.username, data[0])
        input(R.string.password, data[1])
        click(R.string.login_action)
        waitFor(R.string.protected_account)
        assertTrue(
            runBlocking {
                sectionApi
                    .page("films/library/page", account.auth, 10, null, "WILL_WATCH")
                    .items
                    .any { it.id == data[2].toLong() }
            }
        )
        click(R.string.logout)
        compose.waitUntil(10000) { account.session.value == SessionMode.Guest }
        waitFor(R.string.account_start)
        runBlocking { auth.signIn(data[0], data[1]) }
    }

    @Test
    fun delete() {
        runBlocking { account.restore() }
        val data = fixture.readLines()
        val id = account.cachedOwner
        check(profilesLogin() == data[0])
        render()
        compose.onNodeWithContentDescription(label(R.string.settings)).performClick()
        compose.onNodeWithText(label(R.string.delete_account)).performScrollTo()
        click(R.string.delete_account)
        waitFor(R.string.delete_warning)
        click(R.string.delete_account)
        waitFor(R.string.account_start)
        assertFalse(account.signedIn)
        val failure =
            runCatching { runBlocking { authApi.login(CredentialsDto(data[0], data[1])) } }
                .exceptionOrNull()
        assertTrue(failure is retrofit2.HttpException && failure.code() == 401)
        fixture.delete()
    }

    private fun profilesLogin() = runBlocking { profiles.fresh().login }
}
