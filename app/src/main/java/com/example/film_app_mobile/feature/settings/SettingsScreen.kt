package com.example.film_app_mobile.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.NavigationArrow
import com.example.film_app_mobile.components.RequestFeedback
import com.example.film_app_mobile.core.dataStore.AppThemeMode
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.components.ProfileCard
import com.example.film_app_mobile.feature.settings.components.SettingsDialogs
import com.example.film_app_mobile.components.ProfileRow
import com.example.film_app_mobile.feature.settings.state.SettingsDialog
import com.example.film_app_mobile.feature.settings.state.SettingsState
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel(), back: () -> Unit = {}) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    SettingsScreenContent(state = state, viewModel = viewModel, back = back)
}

@Composable
private fun SettingsScreenContent(
    state: SettingsState,
    viewModel: SettingsViewModel,
    back: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    RequestFeedback(
        if (state.dialog != null) RequestStatus.Success else state.request,
        viewModel.request::retry,
        hasContent = true,
        recover = viewModel.request::clearError,
    ) {
        Scaffold(
            containerColor = AppTheme.colors.background,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.settings),
                    background = AppTheme.colors.background,
                    back = back,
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
                ProfileCard(verticalPadding = 8) {
                    ProfileRow(R.drawable.profile_moon, stringResource(R.string.dark_theme)) {
                        Switch(
                            checked = state.themeMode == AppThemeMode.DARK,
                            onCheckedChange = viewModel::setTheme,
                            colors =
                                SwitchDefaults.colors(
                                    checkedTrackColor = AppTheme.colors.accent,
                                    checkedThumbColor = AppTheme.colors.onAccent,
                                    checkedBorderColor = AppTheme.colors.accent,
                                    uncheckedTrackColor = AppTheme.colors.background,
                                    uncheckedThumbColor = AppTheme.colors.textSecondary,
                                    uncheckedBorderColor = AppTheme.colors.border,
                                ),
                        )
                    }
                }
                ProfileCard(verticalPadding = 8) {
                    Box(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = !state.request.busy, role = Role.Button) {
                                viewModel.showDialog(SettingsDialog.Rename)
                            }
                    ) {
                        ProfileRow(
                            icon = R.drawable.edit_login,
                            title = stringResource(R.string.rename_login),
                            subtitle =
                                state.profile?.let {
                                    stringResource(R.string.profile_handle, it.login)
                                },
                        ) {
                            NavigationArrow()
                        }
                    }
                    if (state.profile?.passwordProtected == true) {
                        HorizontalDivider(color = AppTheme.colors.border)
                        Box(
                            Modifier.fillMaxWidth()
                                .clickable(enabled = !state.request.busy, role = Role.Button) {
                                    viewModel.showDialog(SettingsDialog.Password)
                                }
                        ) {
                            ProfileRow(
                                icon = R.drawable.profile_security,
                                title = stringResource(R.string.change_password),
                            ) {
                                NavigationArrow()
                            }
                        }
                    }
                }
                ProfileCard(verticalPadding = 8) {
                    Box(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            try {
                                context.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("tg://resolve?domain=SuvorovSemyon&profile"),
                                    )
                                )
                            } catch (_: android.content.ActivityNotFoundException) {
                                uriHandler.openUri("https://t.me/SuvorovSemyon?profile")
                            }
                        }
                    ) {
                        ProfileRow(
                            R.drawable.profile_chat,
                            stringResource(R.string.profile_contact),
                        ) {
                            NavigationArrow()
                        }
                    }
                }
                Box(
                    Modifier.fillMaxWidth()
                        .clickable(enabled = !state.request.busy, role = Role.Button) {
                            viewModel.showDialog(SettingsDialog.Delete)
                        }
                ) {
                    ProfileCard(verticalPadding = 8) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.profile_trash),
                                null,
                                Modifier.size(22.dp),
                                tint = AppTheme.colors.swipeDislike,
                            )
                            AppText(
                                stringResource(R.string.delete_account),
                                Modifier.weight(1f),
                                style = AppTheme.typography.button,
                                color = AppTheme.colors.swipeDislike,
                            )
                        }
                    }
                }
            }
        }
        SettingsDialogs(state, viewModel)
    }
}
