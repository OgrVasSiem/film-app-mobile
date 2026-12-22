package com.example.film_app_mobile.components.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun AppDialog(
    visible: Boolean,
    dismiss: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    if (!visible) return
    Dialog(onDismissRequest = dismiss, properties = properties, content = content)
}
