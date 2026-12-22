package com.example.film_app_mobile.feature.auth.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.Action
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.auth.state.AuthState
import com.example.film_app_mobile.presentation.RequestStatus

@Composable
internal fun LoginContent(
    modifier: Modifier,
    state: AuthState,
    onBack: () -> Unit,
    onLoginChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    var showPassword by remember { mutableStateOf(false) }
    val invalid = (state.request as? RequestStatus.Error)?.message == R.string.invalid_credentials

    BackHandler { if (!state.request.busy) onBack() }
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppText(
                stringResource(R.string.login_title),
                style = AppTheme.typography.title.copy(fontSize = 24.sp),
            )

            AppText(stringResource(R.string.login_intro), color = AppTheme.colors.textSecondary)
        }

        (state.request as? RequestStatus.Error)?.takeUnless { it.message == R.string.connection_error || it.message == R.string.server_error }?.let { error ->
            AppText(error.text ?: stringResource(error.message), color = AppTheme.colors.swipeDislike)
        }
        LoginField(
            label = stringResource(R.string.username),
            value = state.login,
            onChange = { onLoginChange(com.example.film_app_mobile.components.loginInput(it)) },
            enabled = !state.request.busy,
            invalid = invalid,
            keyboard = KeyboardOptions(imeAction = ImeAction.Next),
        )

        LoginField(
            label = stringResource(R.string.password),
            value = state.password,
            onChange = onPasswordChange,
            enabled = !state.request.busy,
            invalid = invalid,
            keyboard =
                KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            transformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = {
                IconButton(enabled = !state.request.busy, onClick = { showPassword = !showPassword }) {
                    Icon(
                        painterResource(R.drawable.decision_eye),
                        contentDescription =
                            stringResource(
                                if (showPassword) R.string.login_hide else R.string.login_show
                            ),
                        modifier = Modifier.size(20.dp),
                        tint =
                            if (showPassword) AppTheme.colors.accent
                            else AppTheme.colors.textSecondary,
                    )
                }
            },
        )

        Action(
            label =
                stringResource(
                    if (state.request.busy) R.string.login_checking else R.string.login_action
                ),
            enabled =
                !state.request.busy && state.login.isNotBlank() && state.password.isNotEmpty(),
            busy = state.request.busy,
            action = onSubmit,
        )

    }
}

@Composable
private fun LoginField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    invalid: Boolean,
    keyboard: KeyboardOptions,
    transformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppText(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().loginLoadingBorder(!enabled).semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            isError = invalid,
            keyboardOptions = keyboard,
            visualTransformation = transformation,
            trailingIcon = trailing,
            shape = RoundedCornerShape(16.dp),
            colors =
                OutlinedTextFieldDefaults.colors(
                    disabledContainerColor = AppTheme.colors.textField,
                    disabledTextColor = AppTheme.colors.textPrimary,
                    disabledBorderColor = AppTheme.colors.border,
                    focusedContainerColor = AppTheme.colors.textField,
                    unfocusedContainerColor = AppTheme.colors.textField,
                    focusedTextColor = AppTheme.colors.textPrimary,
                    unfocusedTextColor = AppTheme.colors.textPrimary,
                    focusedBorderColor = AppTheme.colors.accent,
                    unfocusedBorderColor = AppTheme.colors.border,
                    errorTextColor = AppTheme.colors.textPrimary,
                    errorContainerColor = AppTheme.colors.errorSurface,
                    cursorColor = AppTheme.colors.accent,
                ),
        )
    }
}

@Composable
private fun Modifier.loginLoadingBorder(loading: Boolean): Modifier {
    if (!loading) return this
    val phase = rememberInfiniteTransition(label = "loginBorder").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "progress",
    )
    val accent = AppTheme.colors.accent
    return drawWithCache {
        val width = 2.dp.toPx()
        val bounds = Rect(0f, 0f, size.width, size.height).deflate(width / 2)
        val path = Path().apply {
            addRoundRect(RoundRect(bounds, CornerRadius(16.dp.toPx() - width / 2)))
        }
        val length = PathMeasure().apply { setPath(path, true) }.length
        val intervals = floatArrayOf(length * .25f, length * .75f)
        onDrawWithContent {
            drawContent()
            if (length > 0f) {
                val effect = PathEffect.dashPathEffect(intervals, length * phase.value)
                drawPath(path, accent, style = Stroke(width, cap = StrokeCap.Round, pathEffect = effect))
            }
        }
    }
}
