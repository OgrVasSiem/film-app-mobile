package com.example.film_app_mobile.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.NavigationArrow
import com.example.film_app_mobile.components.PersonalDeckStatus
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.network.dto.CatalogSection

@Composable
fun SectionsForYou(
    posters: List<String?>,
    section: CatalogSection,
    open: (DeckSource) -> Unit,
    modifier: Modifier = Modifier,
    premium: Boolean = false,
) {
    val available = section.state == "READY" && section.availableCount > 0
    val waiting = section.state == "EXHAUSTED" && section.nextRefreshAt != null
    if (!available && !waiting) return
    Row(
        modifier.fillMaxWidth()
            .heightIn(min = 80.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AppTheme.colors.surface)
            .clickable(
                enabled =
                    (section.state == "READY" && section.availableCount > 0) ||
                        section.state == "EXHAUSTED",
                role = Role.Button,
            ) {
                open(DeckSource.Personal)
            }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (available && posters.any { !it.isNullOrBlank() }) {
            Box(modifier = Modifier.size(78.dp, 60.dp)) {
                posters.filterNotNull().filter { it.isNotBlank() }.take(3).forEachIndexed { i, poster ->
                    Box(
                        Modifier.offset(x = (i * 14 + 5).dp, y = 3.dp)
                            .rotate((i - 1) * 12f)
                            .size(36.dp, 53.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(AppTheme.colors.border)
                    ) {
                        Poster(
                            url = poster,
                            modifier = Modifier.fillMaxSize(),
                            scale = ContentScale.Crop,
                        )
                    }
                }
            }
        }

        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            AppText(
                text = stringResource(R.string.home_evening),
                style = AppTheme.typography.button,
            )

            PersonalDeckStatus(section, premium)
        }

        if (section.state == "READY" && section.availableCount > 0) NavigationArrow()
    }
}
