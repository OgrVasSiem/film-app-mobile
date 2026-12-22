package com.example.film_app_mobile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil3.compose.SubcomposeAsyncImage
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.data.image.AvatarEntryPoint
import dagger.hilt.android.EntryPointAccessors

@Composable
internal fun AccountAvatar(url: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val avatars = if (LocalInspectionMode.current || url == null) null else remember(context) {
        EntryPointAccessors.fromApplication(context, AvatarEntryPoint::class.java).avatars()
    }
    val address = avatars?.resolve(url)
    Box(
        modifier.clip(CircleShape).background(AppTheme.colors.sheet),
        contentAlignment = Alignment.Center,
    ) {
        if (avatars == null || address == null) {
            AvatarPlaceholder()
        } else {
            key(address) {
                SubcomposeAsyncImage(
                    model = address,
                    imageLoader = avatars.loader,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ContentSlot(Modifier.fillMaxSize()) },
                    error = { AvatarPlaceholder() },
                )
            }
        }
    }
}

@Composable
private fun AvatarPlaceholder() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(R.drawable.ic_account_circle),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(.64f),
            tint = AppTheme.colors.accent,
        )
    }
}
