package com.example.film_app_mobile.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.data.image.resolveImageUrl
import com.example.film_app_mobile.core.models.FilmPerson

@Composable
internal fun FilmCredits(people: List<FilmPerson>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppText(
            stringResource(if (people.first().isDirector) R.string.detail_crew_and_cast else R.string.detail_cast),
            style = AppTheme.typography.cardTitle,
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 12.dp
            val width = ((maxWidth - gap * 2) / 3).coerceIn(84.dp, 120.dp)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                people.forEach { person ->
                    Column(
                        Modifier.width(width).semantics(mergeDescendants = true) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PersonPortrait(person.photoUrl)
                        AppText(
                            person.name,
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            style = AppTheme.typography.body,
                            textAlign = TextAlign.Center,
                        )
                        if (person.isDirector) {
                            AppText(
                                stringResource(R.string.detail_director),
                                style = AppTheme.typography.caption,
                                color = AppTheme.colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonPortrait(photoUrl: String?) {
    Box(
        Modifier.fillMaxWidth().aspectRatio(5f / 7f)
            .clip(RoundedCornerShape(4.dp))
            .background(AppTheme.colors.textField),
        contentAlignment = Alignment.Center,
    ) {
        val url = resolveImageUrl(photoUrl)
        if (url == null) {
            PortraitPlaceholder()
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = { PortraitPlaceholder() },
                error = { PortraitPlaceholder() },
            )
        }
    }
}

@Composable
private fun PortraitPlaceholder() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(R.drawable.ic_profile),
            contentDescription = null,
            modifier = Modifier.size(36.dp),
            tint = AppTheme.colors.textSecondary,
        )
    }
}
