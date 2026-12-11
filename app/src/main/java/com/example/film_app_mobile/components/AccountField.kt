package com.example.film_app_mobile.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun AccountField(
    label: String,
    value: String,
    change: (String) -> Unit,
    enabled: Boolean,
    secret: Boolean = false,
    invalid: Boolean = false,
    onFocus: (Boolean) -> Unit = {},
) {
    var reveal by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (secret) AppText(label, style = AppTheme.typography.button)
        OutlinedTextField(
            value = value,
            label = if (secret) null else ({ AppText(label, style = AppTheme.typography.caption) }),
            onValueChange = change,
            modifier = Modifier.fillMaxWidth().onFocusChanged { onFocus(it.isFocused) }.semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            isError = invalid,
            textStyle = AppTheme.typography.body,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = if (secret) KeyboardType.Password else KeyboardType.Ascii,
                    autoCorrectEnabled = false,
                ),
            visualTransformation =
                if (secret && !reveal) PasswordVisualTransformation()
                else VisualTransformation.None,
            trailingIcon = {
                if (secret) {
                    IconButton(enabled = enabled, onClick = { reveal = !reveal }) {
                        Icon(
                            painterResource(R.drawable.decision_eye),
                            stringResource(
                                if (reveal) R.string.login_hide else R.string.login_show
                            ),
                            Modifier.size(20.dp),
                            tint = AppTheme.colors.accent,
                        )
                    }
                } else {
                    Icon(
                        painterResource(R.drawable.edit_login),
                        null,
                        Modifier.size(18.dp),
                        tint = AppTheme.colors.accent,
                    )
                }
            },
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppTheme.colors.textField,
                    unfocusedContainerColor = AppTheme.colors.textField,
                    focusedTextColor = AppTheme.colors.textPrimary,
                    unfocusedTextColor = AppTheme.colors.textPrimary,
                    focusedBorderColor = AppTheme.colors.accent,
                    unfocusedBorderColor = AppTheme.colors.border,
                    errorTextColor = AppTheme.colors.swipeDislike,
                    errorBorderColor = AppTheme.colors.swipeDislike,
                    errorContainerColor = AppTheme.colors.errorSurface,
                    cursorColor = AppTheme.colors.accent,
                ),
        )
    }
}
