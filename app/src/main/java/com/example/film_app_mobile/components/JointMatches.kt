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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.feature.library.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.ui.model.Film

private const val JointPreviewLimit = 4

@Composable
internal fun JointMatches(
    groups: Map<ContentType, List<Film>>,
    openFolder: () -> Unit,
) {
    val count = groups.values.sumOf { it.size }
    val shape = RoundedCornerShape(22.dp)
    val accent = AppTheme.colors.holidayBadge
    var detail by remember { mutableStateOf<Pair<ContentType, Film>?>(null) }
    Column(
        Modifier.fillMaxWidth().background(AppTheme.colors.surface, shape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = .16f), AppTheme.colors.monthBadge.copy(alpha = .1f))
                ),
                shape,
            )
            .border(1.dp, accent.copy(alpha = .45f), shape)
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp)) {
                val heart = painterResource(R.drawable.joint_heart)
                Image(heart, null, Modifier.align(Alignment.BottomStart).size(32.dp).rotate(-15f))
                Image(heart, null, Modifier.align(Alignment.TopEnd).size(19.dp).rotate(18f))
            }
            Column(Modifier.weight(1f)) {
                AppText(stringResource(R.string.joint_saved), style = AppTheme.typography.cardTitle)
                AppText(
                    stringResource(if (count == 0) R.string.joint_saved_empty else R.string.joint_saved_hint),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                )
            }
            AppText(
                count.toString(),
                Modifier.background(accent.copy(alpha = .22f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                style = AppTheme.typography.button,
            )
        }
        if (count > 0) {
            val tileModifier = Modifier.size(96.dp, 144.dp).clip(RoundedCornerShape(12.dp))
            val preview = groups.asSequence()
                .flatMap { (type, films) -> films.asSequence().map { type to it } }
                .take(JointPreviewLimit)
            Row(
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                preview.forEach { (type, film) ->
                    Column(
                        Modifier.width(96.dp)
                            .clickable { detail = type to film },
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(tileModifier) {
                            Poster(film.posterUrl, Modifier.fillMaxSize(), ContentScale.Crop)
                            if (groups.size > 1) {
                                AppText(
                                    stringResource(type.value),
                                    Modifier.align(Alignment.BottomStart).padding(5.dp)
                                        .background(AppTheme.colors.posterScrim, CircleShape)
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    style = AppTheme.typography.caption,
                                    color = AppTheme.colors.onPoster,
                                )
                            }
                        }
                        AppText(
                            film.title,
                            modifier = Modifier.fillMaxWidth(),
                            style = AppTheme.typography.caption,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    modifier = tileModifier.background(AppTheme.colors.dayBadge)
                        .clickable(role = Role.Button, onClick = openFolder),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.material_arrow_forward),
                        contentDescription = stringResource(R.string.joint_open_folder),
                        modifier = Modifier.size(36.dp),
                        tint = AppTheme.colors.onPoster,
                    )
                }
            }
        }
    }
    detail?.let { (type, film) ->
        FilmDetailSheet(film, type = type, dismiss = { detail = null })
    }
}
