package com.example.film_app_mobile.components.dialogs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun MatchDialog(match: com.example.film_app_mobile.core.models.Film, dismiss: () -> Unit) {
    key(match.id) {
        AppAlertDialog(
            stringResource(R.string.joint_matched),
            stringResource(R.string.joint_both),
            dismiss = dismiss,
        ) {
            var visible by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(if (visible) 1f else .65f)
            LaunchedEffect(Unit) { visible = true }
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(128.dp, 176.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Poster(match.posterUrl, Modifier.fillMaxSize(), ContentScale.Crop)
                Icon(
                    painterResource(R.drawable.decision_heart), null, Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp), tint = AppTheme.colors.holidayBadge
                )
            }
            JointNote(match.title, AppTheme.colors.textPrimary)
        }
    }
}
