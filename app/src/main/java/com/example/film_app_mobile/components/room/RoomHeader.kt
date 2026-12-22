package com.example.film_app_mobile.components.room

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.NavigationArrow
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.JointCatalog

@Composable
internal fun RoomHeader(
    back: () -> Unit,
    invitation: Boolean = false,
    catalog: JointCatalog? = null,
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = back, modifier = Modifier.size(48.dp)) {
            NavigationArrow(
                back = true,
                description = stringResource(if (invitation) R.string.joint_back else R.string.nav_back),
                tint = AppTheme.colors.textPrimary,
            )
        }
        Text(
            text = stringResource(if (invitation) R.string.joint_invitation else R.string.joint_title),
            modifier = Modifier.weight(1f).padding(start = 4.dp, end = 8.dp),
            style = RoomText.heading,
            color = AppTheme.colors.textPrimary,
            autoSize = TextAutoSize.StepBased(14.sp, 18.sp, 0.5.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (catalog != null) RoomRounds(catalog, compact = true)
    }
}
