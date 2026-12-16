package com.example.film_app_mobile.feature.profile

import kotlinx.coroutines.launch
import com.example.film_app_mobile.core.models.LibraryFolder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import com.example.film_app_mobile.core.resources.russianQuantity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.JointMatches
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.NavigationArrow
import com.example.film_app_mobile.components.RequestFeedback
import com.example.film_app_mobile.components.StreakDialog
import com.example.film_app_mobile.components.WeekActivityRow
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.components.ProfileCard
import com.example.film_app_mobile.components.ProfileRow
import com.example.film_app_mobile.feature.profile.botomSheets.ProtectionSheet
import com.example.film_app_mobile.feature.profile.state.ProfileState
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun ProfileRoute(
    viewModel: ProfileViewModel = hiltViewModel(),
    openFolder: (LibraryFolder) -> Unit = {},
    openPremium: () -> Unit = {},
    openSettings: () -> Unit = {},
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.open()
        onPauseOrDispose {}
    }

    ProfileScreenContent(
        state = state,
        openFolder = openFolder,
        openPremium = openPremium,
        openSettings = openSettings,
        viewModel = viewModel,
    )
}

@Composable
private fun ProfileScreenContent(
    state: ProfileState,
    openFolder: (LibraryFolder) -> Unit,
    openPremium: () -> Unit,
    openSettings: () -> Unit,
    viewModel: ProfileViewModel,
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var showStreak by remember { mutableStateOf(false) }

    RequestFeedback(
        if (state.protecting) RequestStatus.Success else state.request,
        viewModel.request::retry,
        state.profile != null,
        viewModel.request::clearError,
    ) {
        Scaffold(
            containerColor = AppTheme.colors.background,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.profile_title),
                    background = AppTheme.colors.background,
                    action = {
                        IconButton(onClick = openSettings) {
                            Icon(
                                painterResource(R.drawable.ic_settings),
                                stringResource(R.string.settings),
                                Modifier.size(24.dp),
                                tint = AppTheme.colors.accent,
                            )
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier.fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.profile == null) {
                    for (height in listOf(88, 80, 72, 64)) ContentSlot(Modifier.height(height.dp))
                }
                state.profile?.let { profile ->
                    val premium = profile.premium
                    ProfileCard(
                        borderBrush =
                            if (premium)
                                Brush.linearGradient(
                                    listOf(
                                        AppTheme.colors.gold,
                                        AppTheme.colors.holidayBadge,
                                        AppTheme.colors.monthBadge,
                                    )
                                )
                            else null,
                    ) {
                        Row(
                            Modifier.padding(vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box {
                                Box(
                                    Modifier.size(56.dp)
                                        .background(
                                            if (premium) AppTheme.colors.goldSurface
                                            else AppTheme.colors.sheet,
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_account_circle),
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp),
                                        tint =
                                            if (premium) AppTheme.colors.gold
                                            else AppTheme.colors.accent,
                                    )
                                }
                                if (premium)
                                    Icon(
                                        painterResource(R.drawable.sheet_crown),
                                        null,
                                        Modifier.align(Alignment.TopEnd)
                                            .offset(x = 6.dp, y = (-6).dp)
                                            .size(24.dp)
                                            .background(AppTheme.colors.gold, CircleShape)
                                            .padding(5.dp),
                                        tint = AppTheme.colors.onGold,
                                    )
                            }
                            Column(Modifier.weight(1f)) {
                                AppText(
                                    stringResource(R.string.profile_handle, profile.login),
                                    style = AppTheme.typography.title,
                                )
                                if (premium)
                                    AppText(
                                        stringResource(R.string.premium_active),
                                        style = AppTheme.typography.caption,
                                        color = AppTheme.colors.gold,
                                    )
                            }
                        }
                    }
                    if (premium) {
                        Box(
                            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = openPremium)
                        ) {
                            ProfileCard(premium = true, verticalPadding = 12) {
                                ProfileRow(
                                    icon = R.drawable.sheet_crown,
                                    title = stringResource(R.string.premium_active),
                                    subtitle = stringResource(R.string.profile_premium_hint),
                                    highlighted = true,
                                ) {
                                    NavigationArrow(tint = AppTheme.colors.gold)
                                }
                            }
                        }
                    } else {
                        Box(
                            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = openPremium)
                        ) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                AppTheme.colors.gold,
                                                AppTheme.colors.gold.copy(alpha = .82f),
                                            )
                                        )
                                    )
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    painterResource(R.drawable.sheet_crown),
                                    null,
                                    Modifier.size(44.dp)
                                        .background(
                                            AppTheme.colors.onGold.copy(alpha = .18f),
                                            CircleShape,
                                        )
                                        .padding(10.dp),
                                    tint = AppTheme.colors.onGold,
                                )
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    AppText(
                                        stringResource(R.string.premium_cta_title),
                                        style = AppTheme.typography.title,
                                        color = AppTheme.colors.onGold,
                                    )
                                    AppText(
                                        stringResource(R.string.premium_invite),
                                        style = AppTheme.typography.caption,
                                        color = AppTheme.colors.onGold.copy(alpha = .85f),
                                    )
                                }
                                NavigationArrow(tint = AppTheme.colors.onGold)
                            }
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { showStreak = true }
                    ) {
                        ProfileCard(
                            verticalPadding = 12,
                            borderColor = AppTheme.colors.gold.copy(alpha = .5f),
                        ) {
                            ProfileRow(
                                icon = R.drawable.ic_fire_streak,
                                title = stringResource(R.string.profile_streak_title),
                            ) {
                                AppText(
                                    LocalContext.current.russianQuantity(R.plurals.profile_days, profile.streakDays),
                                    color = AppTheme.colors.gold,
                                    style = AppTheme.typography.button,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            WeekActivityRow(profile.streakDays, profile.activeDays, small = true)
                        }
                    }
                }

                if (state.profile != null) {
                    JointMatches(state.jointMatches) {
                        scope.launch {
                            state.jointMatches.filterValues { it.isNotEmpty() }.keys.singleOrNull()?.let {
                                viewModel.selectLibrary(it)
                            }
                            openFolder(LibraryFolder.JOINT)
                        }
                    }
                }

                ContentType.entries.forEach { type ->
                    val totals = state.totals[type]
                    ProfileCard {
                        AppText(stringResource(type.value), style = AppTheme.typography.title)
                        Spacer(Modifier.height(4.dp))
                        if (totals == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                repeat(3) { ContentSlot(Modifier.height(30.dp)) }
                            }
                        } else {
                            val meta =
                                mapOf(
                                    "WILL_WATCH" to
                                        Triple(
                                            R.string.will_watch,
                                            R.drawable.decision_heart,
                                            AppTheme.colors.willWatch,
                                        ),
                                    "LATER" to
                                        Triple(
                                            R.string.later_folder,
                                            R.drawable.material_schedule,
                                            AppTheme.colors.later,
                                        ),
                                    "WATCHED" to
                                        Triple(
                                            R.string.watched,
                                            R.drawable.decision_eye,
                                            AppTheme.colors.accent,
                                        ),
                                    "WONT_WATCH" to
                                        Triple(
                                            R.string.archive_title,
                                            R.drawable.decision_cross,
                                            AppTheme.colors.wontWatch,
                                        ),
                                )
                            listOf("WILL_WATCH", "LATER", "WATCHED", "WONT_WATCH").forEach { status ->
                                val (label, icon, color) = meta.getValue(status)
                                Row(
                                    Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                        scope.launch {
                                            viewModel.selectLibrary(type)
                                            openFolder(LibraryFolder.valueOf(status))
                                        }
                                    }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        Modifier.size(30.dp)
                                            .background(color.copy(alpha = .16f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painterResource(icon),
                                            null,
                                            Modifier.size(16.dp),
                                            tint = color,
                                        )
                                    }
                                    AppText(
                                        stringResource(label),
                                        Modifier.weight(1f),
                                        color = AppTheme.colors.textPrimary.copy(alpha = .76f),
                                    )
                                    AppText(
                                        (totals[status] ?: 0L).toString(),
                                        style = AppTheme.typography.button,
                                        color = color,
                                    )
                                }
                            }
                        }
                    }
                }
                state.profile?.let { profile ->
                    val protectedAcc = profile.passwordProtected
                    Box(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = !state.request.busy, role = Role.Button) {
                                if (protectedAcc) openSettings() else viewModel.showProtection()
                            }
                    ) {
                        ProfileCard(
                            verticalPadding = 8,
                            borderColor = if (protectedAcc) AppTheme.colors.swipeLike else null,
                        ) {
                            ProfileRow(
                                icon = R.drawable.profile_security,
                                title =
                                    stringResource(
                                        if (protectedAcc) R.string.protected_account
                                        else R.string.protect_profile
                                    ),
                                subtitle =
                                    stringResource(
                                        if (protectedAcc) R.string.password_settings_hint
                                        else R.string.password_not_set
                                    ),
                                tint = if (protectedAcc) AppTheme.colors.swipeLike else null,
                            ) {
                                NavigationArrow(
                                    tint =
                                        if (protectedAcc) AppTheme.colors.swipeLike
                                        else AppTheme.colors.accent
                                )
                            }
                        }
                    }
                }
                if (state.profile?.passwordProtected == true) {
                    Box(
                        Modifier.fillMaxWidth()
                            .clickable(
                                enabled = !state.request.busy,
                                role = Role.Button,
                                onClick = viewModel::logout,
                            )
                    ) {
                        ProfileCard(verticalPadding = 8) {
                            ProfileRow(R.drawable.profile_exit, stringResource(R.string.logout)) {
                                NavigationArrow()
                            }
                        }
                    }
                }
            }
        }
        if (state.protecting) state.profile?.let { profile ->
            ProtectionSheet(
                profile.login, state.request.busy, R.string.protection_intro,
                viewModel::available, viewModel::protect, viewModel::closeProtection,
                loginChangeRequired = profile.loginChangeRequired,
                error = state.request.error,
                clearError = viewModel.request::clearError,
            )
        }
    }
    if (showStreak)
        state.profile?.let { StreakDialog(it.streakDays, it.activeDays) { showStreak = false } }
}
