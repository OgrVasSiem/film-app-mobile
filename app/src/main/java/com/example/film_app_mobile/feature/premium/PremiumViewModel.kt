package com.example.film_app_mobile.feature.premium

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.BuildConfig
import com.example.film_app_mobile.R
import com.example.film_app_mobile.data.billing.PurchaseOutcome
import com.example.film_app_mobile.data.billing.RuStoreBilling
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.feature.premium.state.*
import com.example.film_app_mobile.presentation.ScreenRequest
import com.example.film_app_mobile.core.models.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
class PremiumViewModel
@Inject
constructor(
    private val profiles: ProfileRepository,
    private val savedState: SavedStateHandle,
    private val billing: RuStoreBilling,
) : ViewModel() {
    private val _viewState =
        MutableStateFlow(
            PremiumState(
                savedState["term"] ?: PremiumTerm.QUARTER,
                pending = savedState["pendingPurchase"]
            )
        )
    val viewState = _viewState.asStateFlow()

    private val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    init {
        loadPrices()
        viewModelScope.launch {
            profiles.premium.collect { active ->
                _viewState.update { it.copy(active = active == true) }
            }
        }
        if (billing.configured) viewModelScope.launch { restoreSubscription() }
    }

    fun loadPrices() {
        if (viewState.value.pricesLoading) return
        _viewState.update { it.copy(pricesLoading = true) }
        viewModelScope.launch {
            val ids = PremiumTerm.entries.associateWith(::productIdFor)
            val prices = try {
                billing.prices(ids.values.filter(String::isNotBlank).distinct())
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyMap()
            }
            _viewState.update { state ->
                state.copy(
                    prices = ids.mapNotNull { (term, id) -> prices[id]?.let { term to it } }
                        .toMap(),
                    pricesLoading = false,
                )
            }
        }
    }

    fun select(term: PremiumTerm) {
        if (request.status.busy) return
        savedState["term"] = term
        _viewState.update { it.copy(term = term, notice = null) }
    }

    fun retry() = request.retry()

    fun clearError() = request.clearError()

    fun close() {
        request.reset()
        savedState["term"] = PremiumTerm.QUARTER
        _viewState.update {
            PremiumState(
                PremiumTerm.QUARTER,
                pending = it.pending,
                prices = it.prices,
                pricesLoading = it.pricesLoading,
                active = it.active,
            )
        }
    }

    fun buy() = request.run { continuePurchase(profiles.fresh(), viewState.value.term) }

    suspend fun available(login: String) = profiles.available(login)

    fun protect(login: String, password: String) =
        request.run {
            try {
                continuePurchase(profiles.protect(login, password), viewState.value.term)
            } catch (failure: RequestFailure) {
                profiles.changes.first()?.let { profile ->
                    _viewState.update {
                        it.copy(
                            protectLogin = profile.login,
                            loginChangeRequired = profile.loginChangeRequired,
                        )
                    }
                }
                throw failure
            }
        }

    fun dismissProtection() {
        if (!request.status.busy) _viewState.update { it.copy(protectLogin = null) }
    }

    /** Re-attach an existing RuStore subscription; on 404 retry validation of a pending purchase. */
    suspend fun restoreSubscription() {
        if (profiles.changes.first()?.passwordProtected != true) return
        val sub = runCatching { billing.activeSubscription() }.getOrNull() ?: return
        try {
            profiles.syncSubscription(
                sub.purchaseId,
                sub.productId,
                sub.expirationMillis,
                sub.sandbox
            )
        } catch (failure: RequestFailure) {
            when (failure.code) {
                "PURCHASE_NOT_FOUND" ->
                    viewState.value.pending?.let { p -> request.run { validatePending(p) } }
                        ?: _viewState.update { it.copy(notice = R.string.purchase_not_found) }

                "PURCHASE_TAKEN" ->
                    _viewState.update { it.copy(notice = R.string.purchase_taken) }

                else -> Unit // best-effort restore; profile polling keeps premium in sync
            }
        }
    }

    private suspend fun continuePurchase(profile: Profile, term: PremiumTerm) {
        val pending = viewState.value.pending
        when {
            profile.premium -> {
                clearPending()
                _viewState.update { it.copy(notice = R.string.premium_active, protectLogin = null) }
            }
            // A purchase already happened; re-validate it instead of charging again.
            pending != null -> validatePending(pending)
            !profile.passwordProtected ->
                _viewState.update {
                    it.copy(
                        loginChangeRequired = profile.loginChangeRequired,
                        protectLogin = profile.login,
                        notice = null,
                    )
                }

            else -> checkout(term)
        }
    }

    private suspend fun checkout(term: PremiumTerm) {
        if (!billing.configured) {
            _viewState.update {
                it.copy(term = term, notice = R.string.no_checkout, protectLogin = null)
            }
            return
        }
        val productId = productIdFor(term)
        when (val outcome = billing.purchase(productId)) {
            is PurchaseOutcome.Success -> {
                val p =
                    PendingPurchase(
                        outcome.purchaseId,
                        productId,
                        outcome.invoiceId,
                        outcome.sandbox,
                    )
                setPending(p)
                validatePending(p)
            }

            PurchaseOutcome.Cancelled ->
                _viewState.update { it.copy(notice = R.string.purchase_cancelled) }

            is PurchaseOutcome.Failed ->
                throw RequestFailure(R.string.purchase_failed, outcome.cause as? Exception)

            PurchaseOutcome.Unavailable ->
                _viewState.update { it.copy(notice = R.string.no_checkout) }
        }
    }

    private suspend fun validatePending(p: PendingPurchase) {
        try {
            val confirmed = profiles.validatePurchase(p.purchaseId, p.productId, p.invoiceId, p.sandbox)
            clearPending()
            _viewState.update {
                it.copy(
                    notice = null,
                    protectLogin = null,
                    active = confirmed.premium,
                    purchased = confirmed.premium
                )
            }
        } catch (failure: RequestFailure) {
            when (failure.code) {
                "PASSWORD_REQUIRED" -> {
                    val profile = profiles.changes.first()
                    _viewState.update {
                        it.copy(
                            protectLogin = profile?.login,
                            loginChangeRequired = profile?.loginChangeRequired ?: false,
                            notice = R.string.purchase_password_required,
                        )
                    }
                }

                "PURCHASE_TAKEN" -> {
                    clearPending()
                    _viewState.update {
                        it.copy(notice = R.string.purchase_taken, protectLogin = null)
                    }
                }

                else ->
                    throw RequestFailure(
                        messageFor(failure.code) ?: failure.messageId,
                        failure,
                        failure.text,
                        failure.code,
                    )
            }
        }
    }

    private fun messageFor(code: String?): Int? =
        when (code) {
            "INVALID_PURCHASE" -> R.string.purchase_invalid
            "PRODUCT_MISMATCH" -> R.string.purchase_product_mismatch
            "SANDBOX_NOT_ALLOWED" -> R.string.purchase_sandbox_not_allowed
            "KEY_MISSING" -> R.string.purchase_key_missing
            "PROVIDER_ERROR" -> R.string.purchase_provider_error
            "PURCHASE_NOT_FOUND" -> R.string.purchase_not_found
            else -> null
        }

    private fun setPending(p: PendingPurchase) {
        _viewState.update { it.copy(pending = p) }
        savedState["pendingPurchase"] = p
    }

    private fun clearPending() {
        _viewState.update { it.copy(pending = null) }
        savedState.remove<PendingPurchase>("pendingPurchase")
    }

    private fun productIdFor(term: PremiumTerm): String =
        when (term) {
            PremiumTerm.MONTH -> BuildConfig.RUSTORE_PRODUCT_MONTH
            PremiumTerm.QUARTER -> BuildConfig.RUSTORE_PRODUCT_QUARTER
            PremiumTerm.YEAR -> BuildConfig.RUSTORE_PRODUCT_YEAR
        }
}
