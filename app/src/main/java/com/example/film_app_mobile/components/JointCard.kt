package com.example.film_app_mobile.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme


@Composable
internal fun JointCard(create: () -> Unit, join: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(AppTheme.colors.surface)
            .border(1.dp, AppTheme.colors.border, shape)
    ) {
        JointArtwork()
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(
                stringResource(R.string.joint_title),
                style = AppTheme.typography.title.copy(fontSize = 20.sp, lineHeight = 26.sp),
            )
            AppText(
                stringResource(R.string.joint_subtitle),
                style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = AppTheme.colors.textSecondary,
            )
            JointButton(R.string.joint_create, icon = R.drawable.joint_add, click = create)
            JointButton(R.string.joint_code, secondary = true, pin = true, click = join)
        }
    }
}

@Composable
private fun JointArtwork() {
    Box(
        Modifier.fillMaxWidth().height(152.dp).clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(R.drawable.joint_backdrop),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        TiltedPoster(R.drawable.joint_voyage, -1)
        TiltedPoster(R.drawable.joint_sunset, 1)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    .7f to AppTheme.colors.transparent,
                    1f to AppTheme.colors.surface,
                )
            )
        )
        val heart = painterResource(R.drawable.joint_heart)
        Image(heart, null, Modifier.offset(y = 21.dp).size(50.dp).rotate(-8f))
        Image(heart, null, Modifier.offset(x = 101.dp, y = (-30).dp).size(25.dp).rotate(19f))
        Image(heart, null, Modifier.offset(x = (-102).dp, y = 12.dp).size(20.dp).rotate(-21f))
    }
}

@Composable
private fun TiltedPoster(image: Int, direction: Int) {
    val shape = RoundedCornerShape(10.dp)
    Image(
        painterResource(image),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.offset(x = (direction * 41).dp, y = 3.dp)
            .rotate(direction * 12f)
            .size(84.dp, 126.dp)
            .shadow(10.dp, shape)
            .clip(shape)
            .border(1.5.dp, AppTheme.colors.onPoster.copy(alpha = .8f), shape),
    )
}

@Composable
internal fun JointButton(
    label: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    secondary: Boolean = false,
    icon: Int? = null,
    pin: Boolean = false,
    background: Color = if (secondary) AppTheme.colors.border else AppTheme.colors.accent,
    foreground: Color = if (secondary) AppTheme.colors.textPrimary else AppTheme.colors.onAccent,
    click: () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().clip(CircleShape)
            .background(if (enabled) background else background.copy(alpha = .4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = click)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(20.dp), tint = foreground)
        if (pin) {
            AppText(
                stringResource(R.string.joint_pin),
                Modifier.border(1.dp, foreground, RoundedCornerShape(3.dp)).padding(horizontal = 3.dp),
                style = AppTheme.typography.caption.copy(fontSize = 10.sp, lineHeight = 14.sp),
                color = foreground,
            )
        }
        AppText(
            stringResource(label),
            style = AppTheme.typography.button.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
            textAlign = TextAlign.Center,
            color = foreground,
        )
    }
}
