package com.example.film_app_mobile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.core.dataStore.AppThemeMode
import com.example.film_app_mobile.core.dataStore.RatingPromptDataStore
import com.example.film_app_mobile.core.dataStore.ThemeDataStore
import com.example.film_app_mobile.core.models.SessionMode
import com.example.film_app_mobile.data.billing.RuStoreBilling
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.data.session.InternetConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
internal class MainViewModel
@Inject
constructor(
    private val account: AccountSession,
    private val profiles: ProfileRepository,
    private val themeStore: ThemeDataStore,
    private val billing: RuStoreBilling,
    private val rating: RatingPromptDataStore,
    connection: InternetConnection,
) : ViewModel() {
    init {
        viewModelScope.launch { rating.registerLaunch() }
    }

    val internetAvailable =
        connection.available.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    val themeMode: StateFlow<AppThemeMode> =
        themeStore.themeFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppThemeMode.DARK,
        )

    private var restoring: kotlinx.coroutines.Job? = null

    fun restore() {
        if (restoring?.isActive != true) restoring = viewModelScope.launch { account.restore() }
    }

    suspend fun observeAccountWhileVisible() {
        internetAvailable.collectLatest { connected ->
            if (connected != true) return@collectLatest
            account.restore()
            account.session.collectLatest { mode ->
                if (mode != SessionMode.Server) {
                    return@collectLatest
                }

                verifySubscription()

                while (true) {
                    try {
                        profiles.fresh()
                    } catch (_: RequestFailure) {
                    }

                    delay(60_000.milliseconds)
                }
            }
        }
    }

    private suspend fun verifySubscription() {
        if (!billing.configured || account.profileChanges.value?.passwordProtected != true) return
        val sub = billing.activeSubscription() ?: return
        try {
            profiles.syncSubscription(sub.purchaseId, sub.productId, sub.expirationMillis, sub.sandbox)
        } catch (_: RequestFailure) {
        }
    }
}
