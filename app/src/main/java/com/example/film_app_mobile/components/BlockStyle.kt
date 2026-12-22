package com.example.film_app_mobile.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BlockIcon(
    @DrawableRes icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Icon(painterResource(icon), contentDescription = null, modifier = modifier, tint = tint)
}

internal fun Modifier.blockSurface() = shadow(14.dp, RoundedCornerShape(24.dp))

// CSS gradient angles run clockwise from the top. Project the corners onto that axis.
internal fun Modifier.blockGradient(
    angle: Int,
    vararg stops: Pair<Float, Color>,
) = drawWithCache {
    val radians = Math.toRadians(angle.toDouble())
    val axis = Offset(sin(radians).toFloat(), -cos(radians).toFloat())
    val extent = axis * (abs(axis.x) * size.width + abs(axis.y) * size.height) * .5f
    val center = Offset(size.width / 2f, size.height / 2f)
    val brush = Brush.linearGradient(*stops, start = center - extent, end = center + extent)
    onDrawBehind { drawRect(brush) }
}

internal fun Modifier.blockGlow(
    color: Color,
    x: Dp,
    y: Dp,
    radius: Dp,
    fromEnd: Boolean = true,
) = drawWithCache {
    val origin = Offset(if (fromEnd) size.width - x.toPx() else x.toPx(), y.toPx())
    val brush = Brush.radialGradient(
        colors = listOf(color, color.copy(alpha = 0f)),
        center = origin,
        radius = radius.toPx(),
    )
    onDrawBehind { drawRect(brush) }
}

@Composable
internal fun BlockAction(
    text: String,
    @DrawableRes icon: Int,
    colors: List<Color>,
    tint: Color,
    modifier: Modifier = Modifier,
    leading: Boolean = false,
    height: Dp = 36.dp,
    horizontalPadding: Dp = 14.dp,
) {
    Row(
        modifier
            .heightIn(min = height)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors))
            .padding(horizontal = horizontalPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading) BlockIcon(icon, tint)
        AppText(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = AppTheme.typography.button.copy(
                fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
            ),
            color = tint,
        )
        if (!leading) BlockIcon(icon, tint)
    }
}

@Composable
internal fun ScaledArtwork(
    width: Dp,
    height: Dp,
    available: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val scale = (available / width).coerceIn(.1f, 1f)
    Box(
        modifier = Modifier
            .size(width * scale, height * scale)
            .wrapContentSize(unbounded = true)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .size(width, height),
        content = content,
    )
}
