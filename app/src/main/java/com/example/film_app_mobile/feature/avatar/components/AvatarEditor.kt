package com.example.film_app_mobile.feature.avatar.components

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.AvatarCrop

@Composable
internal fun AvatarEditor(
    photo: Bitmap,
    crop: AvatarCrop,
    busy: Boolean,
    adjust: (Float, Float, Float) -> Unit,
) {
    val image = remember(photo) { photo.asImageBitmap() }
    val zoomLabel = stringResource(R.string.avatar_zoom)
    Canvas(
        Modifier.widthIn(max = 300.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(androidx.compose.ui.graphics.Color.White)
            .border(2.dp, AppTheme.colors.accent, CircleShape)
            .pointerInput(photo, busy) {
                if (!busy) detectTransformGestures { _, pan, scale, _ ->
                    adjust(scale, pan.x / size.width, pan.y / size.height)
                }
            }
    ) {
        val frame = crop.frame(photo.width, photo.height)
        drawImage(
            image,
            srcOffset = IntOffset(frame.left, frame.top),
            srcSize = IntSize(frame.width(), frame.height()),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.Medium,
        )
    }
    AppText(stringResource(R.string.avatar_crop), color = AppTheme.colors.textSecondary)
    Slider(
        value = crop.zoom,
        onValueChange = { adjust(it / crop.zoom, 0f, 0f) },
        valueRange = 1f..5f,
        modifier = Modifier.semantics { contentDescription = zoomLabel },
        enabled = !busy,
        colors = SliderDefaults.colors(
            thumbColor = AppTheme.colors.accent,
            activeTrackColor = AppTheme.colors.accent,
            inactiveTrackColor = AppTheme.colors.border,
        ),
    )
}
