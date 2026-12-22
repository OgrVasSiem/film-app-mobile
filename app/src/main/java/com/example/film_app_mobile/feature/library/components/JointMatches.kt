package com.example.film_app_mobile.feature.library.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.*
import com.example.film_app_mobile.components.botomSheets.FilmDetailSheet
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.JointGroup
import com.example.film_app_mobile.core.models.forGroup

private const val JointPreviewLimit = 4

@Composable
internal fun JointMatches(
    groups: Map<ContentType, List<Film>>,
    filters: List<JointGroup> = emptyList(),
    selected: String? = null,
    select: (String?) -> Unit = {},
    clear: (() -> Unit)? = null,
    start: () -> Unit = {},
    openFolder: () -> Unit,
) {
    val visible = remember(groups, filters, selected) {
        groups.mapValues { (_, films) -> films.forGroup(filters, selected) }
    }
    val count = visible.values.sumOf { it.size }
    val colors = AppTheme.colors
    var detail by remember { mutableStateOf<Pair<ContentType, Film>?>(null) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            .blockSurface()
            .blockGradient(135, 0f to colors.blockBerry, .42f to colors.blockPurple, 1f to colors.blockBlue)
            .blockGlow(colors.blockCoral.copy(.28f), 30.dp, 0.dp, 99.dp)
            .padding(vertical = 16.dp),
    ) {
        HistoryHeading(count, openFolder, clear)
        if (groups.values.all { it.isEmpty() }) {
            EmptyJointHistory(groups.keys.firstOrNull() ?: ContentType.FILM, start)
        } else {
            JointParticipants(filters, selected, select)
            key(selected) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp)
                        .horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    visible.asSequence()
                        .flatMap { (type, films) -> films.asSequence().map { type to it } }
                        .take(JointPreviewLimit)
                        .forEach { item ->
                            JointPoster(item.second) { detail = item }
                        }
                }
            }
        }
    }
    detail?.let { (type, film) ->
        FilmDetailSheet(film = film, type = type, dismiss = { detail = null })
    }
}

@Composable
private fun HistoryHeading(count: Int, open: () -> Unit, clear: (() -> Unit)?) {
    val colors = AppTheme.colors
    val folder = stringResource(R.string.joint_open_folder)
    val menu = stringResource(R.string.joint_history_menu)
    var expanded by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = stringResource(R.string.joint_saved),
                modifier = Modifier.weight(1f, fill = false),
                style = AppTheme.typography.cardTitle.copy(fontSize = 18.sp, lineHeight = 19.sp),
                color = colors.onPoster,
            )
            Box(
                Modifier.size(24.dp).background(colors.blockCoral.copy(.18f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BlockIcon(R.drawable.ic_block_heart_13, colors.blockCoral)
                BlockIcon(
                    R.drawable.ic_block_users_10, colors.onPoster,
                    Modifier.align(Alignment.BottomEnd).offset(2.dp, 2.dp),
                )
            }
        }
        Row(
            Modifier.heightIn(min = 36.dp)
                .semantics { contentDescription = folder }
                .clickable(role = Role.Button, onClick = open),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = stringResource(R.string.joint_history_all, count),
                color = colors.blockCoral,
                style = AppTheme.typography.button.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
            )
            BlockIcon(R.drawable.ic_block_arrow_right_15, colors.blockCoral)
        }
        Spacer(Modifier.width(4.dp))
        Box {
            Box(
                Modifier.size(36.dp).clip(CircleShape).semantics { contentDescription = menu }
                    .clickable(enabled = clear != null, role = Role.Button) { expanded = true },
                contentAlignment = Alignment.Center,
            ) {
                BlockIcon(R.drawable.ic_block_more_horizontal_19, colors.onPoster.copy(.8f))
            }
            DropdownMenu(
                expanded = expanded && clear != null,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = colors.surface,
            ) {
                DropdownMenuItem(
                    text = { AppText(stringResource(R.string.joint_history_clear), color = colors.swipeDislike) },
                    onClick = {
                        expanded = false
                        clear?.invoke()
                    },
                )
            }
        }
    }
}

@Composable
private fun JointPoster(film: Film, open: () -> Unit) {
    Column(
        Modifier.width(104.dp).clickable(role = Role.Button, onClick = open),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(104.dp, 156.dp).clip(RoundedCornerShape(12.dp))) {
            Poster(film.posterUrl, Modifier.fillMaxSize(), ContentScale.Crop)
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp)
                    .size(24.dp).background(AppTheme.colors.blockRose, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BlockIcon(R.drawable.ic_block_heart_12, AppTheme.colors.onPoster)
            }
        }
        AppText(
            text = film.title,
            style = AppTheme.typography.caption.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 15.sp),
            color = AppTheme.colors.blockTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
