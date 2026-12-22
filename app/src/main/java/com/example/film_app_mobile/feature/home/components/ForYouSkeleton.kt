package com.example.film_app_mobile.feature.home.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.blockGradient
import com.example.film_app_mobile.components.blockSurface
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme

@Composable
internal fun ForYouSkeleton(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val phase = rememberInfiniteTransition().animateFloat(
        0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)),
    )
    val fill = colors.onPoster.copy(.1f)
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.fillMaxWidth().height(180.dp).blockSurface()
            .blockGradient(120, 0f to colors.blockSurface, 1f to colors.blockBlue)
            .drawWithContent {
                drawContent()
                val x = phase.value * (size.width + size.height) - size.height
                drawRect(
                    Brush.linearGradient(
                        listOf(fill.copy(0f), fill.copy(.12f), fill.copy(0f)),
                        Offset(x, 0f), Offset(x + size.height * .65f, size.height * .3f),
                    )
                )
            }
    ) {
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = 20.dp).fillMaxWidth(.49f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.size(90.dp, 14.dp).background(fill, shape))
            Spacer(Modifier.size(190.dp, 18.dp).background(fill, shape))
            Spacer(Modifier.size(150.dp, 18.dp).background(fill, shape))
            Spacer(Modifier.size(150.dp, 36.dp).background(fill, CircleShape))
        }
        Row(
            Modifier.align(Alignment.CenterEnd).fillMaxWidth(.46f).padding(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(.44f).height(126.dp).rotate(-8f).background(fill, shape))
            Spacer(Modifier.weight(.56f).height(153.dp).background(fill.copy(.15f), shape))
        }
        AppText(
            text = stringResource(R.string.for_you_loading),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp)
                .background(colors.blockSurface, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
            style = AppTheme.typography.caption.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = colors.blockCaption,
        )
    }
}
