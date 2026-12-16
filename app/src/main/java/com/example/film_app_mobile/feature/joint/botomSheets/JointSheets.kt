package com.example.film_app_mobile.feature.joint.botomSheets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppAlertDialog
import com.example.film_app_mobile.components.AppBottomSheet
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.components.PosterRating
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.feature.joint.components.JointNote
import com.example.film_app_mobile.feature.joint.state.JointSheet
import com.example.film_app_mobile.feature.joint.state.JointState
import com.example.film_app_mobile.feature.library.botomSheets.FilmDetailSheet

@Composable
internal fun JointSheets(
    state: JointState,
    vm: JointViewModel,
    premium: () -> Unit,
    close: () -> Unit = {},
    join: () -> Unit = {},
) {
    val sheet = state.sheet
    when (sheet) {
        JointSheet.JOIN -> AppBottomSheet(
            vm::dismiss, title = stringResource(R.string.joint_join), subtitle = stringResource(R.string.joint_join_note),
        ) {
            val error = state.error != null
            val focus = LocalFocusManager.current
            BasicTextField(
                value = state.code,
                onValueChange = {
                    vm.editCode(it)
                    if (vm.viewState.value.code.length == 6) focus.clearFocus()
                },
                modifier = Modifier.fillMaxWidth().background(AppTheme.colors.textField, RoundedCornerShape(16.dp))
                    .border(1.dp, if (error) AppTheme.colors.swipeDislike else AppTheme.colors.accent, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                singleLine = true,
                enabled = !state.busy && !state.rateLimited,
                textStyle = AppTheme.typography.accountTitle.copy(
                    fontFamily = FontFamily.Monospace, letterSpacing = 8.sp,
                    color = if (error) AppTheme.colors.swipeDislike else AppTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(AppTheme.colors.accent),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii),
            )
            Feedback(state)
            if (state.rateLimited && state.error == null) JointNote(stringResource(R.string.joint_slow))
            JointButton(R.string.joint_submit, enabled = state.code.length == 6 && !state.busy && !state.rateLimited) {
                join()
            }
        }
        JointSheet.MATCHES -> AppBottomSheet(vm::dismiss, title = stringResource(R.string.joint_matches)) {
            Feedback(state)
            if (state.error != null) JointButton(R.string.retry) { vm.matches() }
            else if (state.history.isEmpty() && !state.busy) {
                JointNote(stringResource(R.string.joint_no_matches))
                JointNote(stringResource(R.string.joint_no_matches_note))
            }
            state.history.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { film ->
                        Column(Modifier.weight(1f).clickable { vm.showDetail(film) }) {
                            Box(Modifier.fillMaxWidth().aspectRatio(.75f).clip(RoundedCornerShape(16.dp))) {
                                Poster(film.posterUrl, Modifier.fillMaxSize(), ContentScale.Crop)
                                PosterRating(film.rating?.value)
                            }
                            AppText(film.title, Modifier.padding(top = 6.dp), style = AppTheme.typography.button)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            JointButton(R.string.joint_resume) { vm.dismiss() }
        }
        JointSheet.CLOSE -> androidx.compose.material3.AlertDialog(
            onDismissRequest = vm::dismiss,
            containerColor = AppTheme.colors.surface,
            shape = RoundedCornerShape(24.dp),
            title = { AppText(stringResource(R.string.joint_close_title), style = AppTheme.typography.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    JointNote(stringResource(R.string.joint_close_note))
                    Feedback(state)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JointButton(R.string.joint_cancel, Modifier.weight(1f), enabled = !state.busy, secondary = true) {
                        vm.dismiss()
                    }
                    JointButton(
                        R.string.joint_close, Modifier.weight(1.4f), enabled = !state.busy,
                        background = AppTheme.colors.wontWatch, foreground = AppTheme.colors.onWontWatch,
                        click = close,
                    )
                }
            },
        )
        JointSheet.LIMIT, JointSheet.PARTNER_LIMIT, JointSheet.PREMIUM ->
            JointLimitSheet(state, vm, premium)
        null -> Unit
    }
    val detail = state.detail
    val match = state.celebrations.firstOrNull()
    if (detail != null) {
        val type = ContentType.entries.find { it.apiKey == state.room?.contentType } ?: state.type
        FilmDetailSheet(detail.ui(), type = type, dismiss = { vm.showDetail(null) })
    } else if (match != null && sheet == null) {
        key(match.id) {
            AppAlertDialog(
                stringResource(R.string.joint_matched),
                stringResource(R.string.joint_both),
                dismiss = vm::dismissMatch,
            ) {
                var visible by remember { mutableStateOf(false) }
                val scale by animateFloatAsState(if (visible) 1f else .65f)
                LaunchedEffect(Unit) { visible = true }
                Box(
                    Modifier.align(Alignment.CenterHorizontally).size(128.dp, 176.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Poster(match.posterUrl, Modifier.fillMaxSize(), ContentScale.Crop)
                    Icon(painterResource(R.drawable.decision_heart), null, Modifier.align(Alignment.BottomEnd)
                        .padding(8.dp).size(32.dp), tint = AppTheme.colors.holidayBadge)
                }
                JointNote(match.title, AppTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
internal fun Feedback(state: JointState) {
    if (state.busy) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), color = AppTheme.colors.accent)
        }
    }
    state.error?.let { JointNote(stringResource(it), AppTheme.colors.swipeDislike) }
    state.notice?.let { JointNote(stringResource(it), AppTheme.colors.accent) }
}
