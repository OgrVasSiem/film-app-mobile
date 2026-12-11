package com.example.film_app_mobile.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun AppTopBar(
    title: String,
    icon: Painter? = null,
    subtitle: String? = null,
    background: Color = AppTheme.colors.surface,
    action: @Composable () -> Unit = {},
    back: (() -> Unit)? = null,
) {
    val titleUi: @Composable () -> Unit = {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        painter = icon,
                        contentDescription = null,
                        modifier = Modifier.size(35.dp),
                        tint = Color.Unspecified,
                    )

                    Spacer(modifier = Modifier.width(12.dp))
                }

                AppText(title, style = AppTheme.typography.title, maxLines = 1)
            }

            subtitle?.let { AppText(text = it, style = AppTheme.typography.caption, maxLines = 1) }
        }
    }

    TopAppBar(
        title = titleUi,
        actions = { action() },
        navigationIcon = {
            if (back != null)
                androidx.compose.material3.IconButton(onClick = back) {
                    NavigationArrow(
                        back = true,
                        description =
                            androidx.compose.ui.res.stringResource(
                                com.example.film_app_mobile.R.string.nav_back
                            ),
                    )
                }
        },
        windowInsets = WindowInsets.statusBars,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = background),
    )
}
