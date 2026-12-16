package com.example.film_app_mobile.feature.auth.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun WelcomeContent(
    modifier: Modifier,
    request: RequestStatus,
    onStart: () -> Unit,
    onLogin: () -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.welcome_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Spacer(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(
                        AppTheme.colors.posterScrim.copy(alpha = .64f),
                        AppTheme.colors.posterScrim.copy(alpha = .88f),
                    )
                )
            )
        )
        Column(
            modifier = Modifier.safeDrawingPadding()
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppText(
                stringResource(R.string.app_name),
                style = AppTheme.typography.button,
                color = AppTheme.colors.onPoster,
            )
            Spacer(Modifier.height(8.dp))
            AppText(
                stringResource(R.string.welcome_headline),
                style = AppTheme.typography.accountTitle.copy(fontSize = 32.sp, lineHeight = 38.sp),
                color = AppTheme.colors.onPoster,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                WelcomeBenefit(R.drawable.sheet_clapperboard, R.string.welcome_discover, R.string.welcome_discover_body, AppTheme.colors.accent)
                WelcomeBenefit(R.drawable.decision_heart, R.string.welcome_choose, R.string.welcome_choose_body, AppTheme.colors.holidayBadge)
                WelcomeBenefit(R.drawable.ic_library, R.string.welcome_save, R.string.welcome_save_body, AppTheme.colors.gold)
            }
            Spacer(Modifier.height(24.dp))
            Action(
                label =
                    stringResource(
                        if (request.busy) R.string.account_creating else R.string.account_start
                    ),
                enabled = !request.busy,
                busy = request.busy,
                action = onStart,
            )
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(enabled = !request.busy, role = Role.Button, onClick = onLogin),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = stringResource(R.string.existing_account),
                    textAlign = TextAlign.Center,
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.onPoster,
                )
            }
            AppText(
                text = stringResource(R.string.welcome_profile_note),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.onPosterSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WelcomeBenefit(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes description: Int,
    accent: Color,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(46.dp).background(accent, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), null, Modifier.size(24.dp), tint = AppTheme.colors.onPoster)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AppText(stringResource(title), style = AppTheme.typography.button, color = AppTheme.colors.onPoster)
            AppText(stringResource(description), style = AppTheme.typography.body, color = AppTheme.colors.onPosterSecondary)
        }
    }
}
