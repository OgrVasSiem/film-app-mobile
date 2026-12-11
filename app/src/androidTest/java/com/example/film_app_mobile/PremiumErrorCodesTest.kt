package com.example.film_app_mobile

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.SessionDto
import com.example.film_app_mobile.data.billing.ActiveSubscription
import com.example.film_app_mobile.data.billing.PurchaseOutcome
import com.example.film_app_mobile.data.billing.RuStoreBilling
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.premium.PremiumViewModel
import com.example.film_app_mobile.feature.premium.state.PremiumTerm
import com.example.film_app_mobile.presentation.RequestStatus
import java.util.UUID
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Server-side RuStore validation error codes drive distinct premium flows. */
class PremiumErrorCodesTest {
    private val app: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private class FakeBilling(context: Context, var sub: ActiveSubscription? = null) :
        RuStoreBilling(context) {
        override val configured = true
        var labels = emptyMap<String, String>()
        override suspend fun prices(productIds: List<String>) = labels.filterKeys { it in productIds }

        override suspend fun purchase(productId: String) =
            PurchaseOutcome.Success("p1", "inv1", true)

        override suspend fun activeSubscription() = sub
    }

    private fun profile(premium: Boolean = false, protected: Boolean = true) =
        ProfileDto(1, "demo", premium, true, protected, 0)

    private fun ok(dto: ProfileDto) =
        MockResponse.Builder()
            .body(
                """{"id":${dto.id},"login":"${dto.login}","premium":${dto.premium},"adsEnabled":true,"passwordProtected":${dto.passwordProtected},"streakDays":0}"""
            )
            .build()

    private fun err(status: Int, code: String) =
        MockResponse.Builder()
            .code(status)
            .body("""{"code":"$code","message":"$code"}""")
            .build()

    private fun await(timeoutMs: Long = 5000, cond: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!cond() && System.currentTimeMillis() - start < timeoutMs) Thread.sleep(50)
        assertTrue("condition not met in time", cond())
    }

    private fun harness(server: MockWebServer, billing: FakeBilling): PremiumViewModel {
        val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
        val api = stack.retrofit.create(ProfileApi::class.java)
        val session = AccountSession(app, api, UUID.randomUUID().toString())
        runBlocking { session.start(SessionDto(UUID.randomUUID().toString(), profile())) }
        return PremiumViewModel(ProfileRepository(session, api), SavedStateHandle(), billing)
    }

    @Test
    fun newGuestKeepsServerEntitlementWithAnActiveStoreSubscription() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
            val api = stack.retrofit.create(ProfileApi::class.java)
            val account = AccountSession(app, api, UUID.randomUUID().toString())
            try {
                account.start(SessionDto("previous", profile(premium = true)))
                account.endSession()
                val guest = profile(protected = false).copy(id = 2)
                account.start(SessionDto("guest", guest))
                val profiles = ProfileRepository(account, api)
                val billing = FakeBilling(app, ActiveSubscription("previous", "prod", Long.MAX_VALUE, true))
                val vm = PremiumViewModel(profiles, SavedStateHandle(), billing)
                vm.restoreSubscription()
                assertEquals(0, server.requestCount)
                server.enqueue(ok(guest))
                profiles.fresh()
                assertEquals(false, account.profileChanges.value?.premium)
                assertEquals(true, account.profileChanges.value?.adsEnabled)
                assertEquals(false, vm.viewState.value.active)
            } finally {
                account.endSession()
            }
        }
        Unit
    }

    @Test
    fun retryLoadsPricesForTheMatchingTerms() {
        MockWebServer().use { server ->
            server.start()
            val billing = FakeBilling(app)
            val vm = harness(server, billing)
            await { !vm.viewState.value.pricesLoading }
            assertTrue(vm.viewState.value.prices.isEmpty())
            billing.labels = mapOf(
                BuildConfig.RUSTORE_PRODUCT_YEAR to "987 ₽",
                BuildConfig.RUSTORE_PRODUCT_MONTH to "123 ₽",
                BuildConfig.RUSTORE_PRODUCT_QUARTER to "456 ₽",
            )
            vm.loadPrices()
            await { vm.viewState.value.prices.size == 3 }
            assertEquals("123 ₽", vm.viewState.value.prices[PremiumTerm.MONTH])
            assertEquals("456 ₽", vm.viewState.value.prices[PremiumTerm.QUARTER])
            assertEquals("987 ₽", vm.viewState.value.prices[PremiumTerm.YEAR])
        }
    }

    @Test
    fun passwordRequiredOpensProtectionThenRevalidates() {
        MockWebServer().use { server ->
            server.start()
            val vm = harness(server, FakeBilling(app))
            server.enqueue(ok(profile())) // buy -> fresh
            server.enqueue(err(409, "PASSWORD_REQUIRED")) // validate
            vm.buy()
            await { vm.viewState.value.protectLogin != null }
            assertEquals("demo", vm.viewState.value.protectLogin)
            assertEquals(R.string.purchase_password_required, vm.viewState.value.notice)
            // after setting password the pending purchase is re-validated, not re-charged
            server.enqueue(ok(profile(premium = true))) // validate retry
            vm.protect("demo", "password1")
            await { vm.viewState.value.active && vm.viewState.value.purchased }
            assertNull(vm.viewState.value.pending)
            assertNull(vm.viewState.value.protectLogin)
        }
    }

    @Test
    fun purchaseTakenShowsLoginNotice() {
        MockWebServer().use { server ->
            server.start()
            val vm = harness(server, FakeBilling(app))
            server.enqueue(ok(profile()))
            server.enqueue(err(403, "PURCHASE_TAKEN"))
            vm.buy()
            await { vm.viewState.value.notice == R.string.purchase_taken }
            assertNull(vm.viewState.value.protectLogin)
            assertNull(vm.viewState.value.request.error)
        }
    }

    @Test
    fun providerErrorSurfacesRetryableMessage() {
        MockWebServer().use { server ->
            server.start()
            val vm = harness(server, FakeBilling(app))
            server.enqueue(ok(profile()))
            server.enqueue(err(503, "PROVIDER_ERROR"))
            vm.buy()
            await { vm.viewState.value.request.error != null }
            assertEquals(
                R.string.purchase_provider_error,
                (vm.viewState.value.request as RequestStatus.Error).message,
            )
        }
    }

    @Test
    fun syncNotFoundRevalidatesPendingPurchase() {
        MockWebServer().use { server ->
            server.start()
            val billing = FakeBilling(app)
            val vm = harness(server, billing)
            // a purchase whose validation failed leaves a pending purchase
            server.enqueue(ok(profile()))
            server.enqueue(err(503, "PROVIDER_ERROR"))
            vm.buy()
            await { vm.viewState.value.request.error != null }
            // restore: server does not know the subscription -> re-validate pending
            billing.sub = ActiveSubscription("p1", "prod", null, true)
            server.enqueue(err(404, "PURCHASE_NOT_FOUND")) // sync
            server.enqueue(ok(profile(premium = true))) // validate
            runBlocking { vm.restoreSubscription() }
            await { vm.viewState.value.active && vm.viewState.value.purchased }
            assertNull(vm.viewState.value.pending)
        }
    }

    @Test
    fun syncNotFoundWithoutPendingShowsNotice() {
        MockWebServer().use { server ->
            server.start()
            val billing = FakeBilling(app)
            val vm = harness(server, billing)
            billing.sub = ActiveSubscription("p1", "prod", null, true)
            server.enqueue(err(404, "PURCHASE_NOT_FOUND")) // sync
            runBlocking { vm.restoreSubscription() }
            await { vm.viewState.value.notice == R.string.purchase_not_found }
        }
    }
}
