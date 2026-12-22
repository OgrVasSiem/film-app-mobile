package com.example.film_app_mobile.feature.home.botomSheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.components.botomSheets.AppBottomSheet
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.home.JointEntryViewModel
import com.example.film_app_mobile.feature.home.state.EntryState

@Composable
internal fun JoinSheet(state: EntryState, vm: JointEntryViewModel, join: () -> Unit) {
    val focus = LocalFocusManager.current
    AppBottomSheet(
        visible = state.joining,
        dismiss = vm::dismiss,
        dismissEnabled = !state.busy,
        title = stringResource(R.string.joint_join),
        subtitle = stringResource(R.string.joint_join_note),
    ) {
        BasicTextField(
            value = state.code,
            onValueChange = {
                vm.editCode(it)
                if (vm.viewState.value.code.length == 6) focus.clearFocus()
            },
            modifier = Modifier.fillMaxWidth().background(AppTheme.colors.textField, RoundedCornerShape(16.dp)).padding(16.dp),
            singleLine = true,
            enabled = !state.busy,
            textStyle = AppTheme.typography.accountTitle.copy(
                letterSpacing = 8.sp,
                color = AppTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            ),
        )
        if (state.confirming) JointNote(stringResource(R.string.joint_switch_warning), AppTheme.colors.gold)
        state.error?.let { JointNote(stringResource(it), AppTheme.colors.swipeDislike) }
        JointButton(
            if (state.confirming) R.string.joint_switch else R.string.joint_submit,
            enabled = state.code.length == 6 && !state.busy,
            click = join,
        )
    }
}
