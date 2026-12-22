package com.example.film_app_mobile

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.film_app_mobile.components.RequestHost
import com.example.film_app_mobile.components.LocalOffline
import com.example.film_app_mobile.core.dataStore.AppThemeMode
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.SessionMode
import com.example.film_app_mobile.data.billing.RuStoreBilling
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.home.HomePreview
import com.example.film_app_mobile.feature.onboarding.OnboardingRoute
import com.example.film_app_mobile.navigation.MovieApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.getValue
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var account: AccountSession
    @Inject
    lateinit var billing: RuStoreBilling

    private val viewModel: MainViewModel by viewModels()

    private var invite by mutableStateOf<String?>(null)

    private fun acceptInvitation(intent: Intent) {
        val uri = intent.data ?: return
        if (intent.action == Intent.ACTION_VIEW && uri.scheme == "kinozavr" &&
            uri.authority == "join" && uri.path.isNullOrEmpty()
        ) {
            invite = uri.getQueryParameter("code")?.takeIf {
                it.matches(Regex("[A-Za-z0-9]{6}"))
            }?.uppercase()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pendingInvite", invite)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        acceptInvitation(intent)
        billing.handleIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) acceptInvitation(intent)
        else invite = savedInstanceState.getString("pendingInvite")
        billing.handleIntent(intent)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.observeAccountWhileVisible() }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val dark = viewModel.themeMode.collectAsStateWithLifecycle()

            val isDark = dark.value == AppThemeMode.DARK
            AppTheme(darkTheme = isDark) {
                val transparent = AppTheme.colors.transparent.toArgb()
                val fallback = AppTheme.colors.systemBarFallback.toArgb()

                SideEffect {
                    val style =
                        if (isDark) SystemBarStyle.dark(transparent)
                        else SystemBarStyle.light(transparent, fallback)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                }

                val connected by viewModel.internetAvailable.collectAsStateWithLifecycle()
                val session by account.session.collectAsStateWithLifecycle()

                RequestHost(
                    offline = connected == false,
                    restoring = session == SessionMode.Retry,
                    retrySession = viewModel::restore,
                    hasTopBar = session != SessionMode.Guest,
                ) {
                    when (session) {
                        SessionMode.Restoring -> HomePreview()
                        SessionMode.Retry -> HomePreview()
                        SessionMode.Server -> {
                            val profile by account.profileChanges.collectAsStateWithLifecycle()
                            var onboardingDone by
                            remember(session) { mutableStateOf(!account.onboardingPending) }
                            if (onboardingDone)
                                MovieApp(
                                    signedIn = true,
                                    adsEnabled = profile?.let { it.adsEnabled && !it.premium } == true,
                                    premium = profile?.premium == true,
                                    invitation = invite,
                                    consumed = { invite = null },
                                )
                            else
                                OnboardingRoute {
                                    account.completeOnboarding()
                                    onboardingDone = true
                                }
                        }

                        SessionMode.Guest -> MovieApp(false)
                    }
                }
            }
        }
    }
}
