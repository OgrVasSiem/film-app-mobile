package com.example.film_app_mobile.components.botomSheets

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.components.PosterRating
import com.example.film_app_mobile.components.room.JointHistoryViewModel
import com.example.film_app_mobile.components.room.JointNote
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.JointRoom

@Composable
internal fun JointHistorySheet(
    room: JointRoom,
    history: JointHistoryViewModel,
    dismiss: () -> Unit,
    detail: (Film) -> Unit,
) {
    val state by history.viewState.collectAsStateWithLifecycle()
    LaunchedEffect(room.roomId, room.round, room.matches) { history.load(room.roomId) }
    AppBottomSheet(
        dismiss = dismiss,
        title = stringResource(R.string.joint_matches)
    ) {
        if (state.loading || state.roomId != room.roomId) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(2) {
                        com.example.film_app_mobile.components.ContentSlot(Modifier.weight(1f).aspectRatio(.75f))
                    }
                }
            }
        } else if (state.error != null) {
            JointNote(stringResource(requireNotNull(state.error)), AppTheme.colors.swipeDislike)
            JointButton(R.string.retry) { history.load(room.roomId) }
        } else if (state.films.isEmpty()) {
            JointNote(stringResource(R.string.joint_no_matches))
            JointNote(stringResource(R.string.joint_no_matches_note))
        }
        if (room.roomId == state.roomId) state.films.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { film ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { detail(film) }) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(.75f)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            Poster(film.posterUrl, Modifier.fillMaxSize(), ContentScale.Crop)
                            PosterRating(film.rating)
                        }
                        AppText(
                            film.title,
                            Modifier.padding(top = 6.dp),
                            style = AppTheme.typography.button
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        JointButton(R.string.joint_resume) { dismiss() }
    }
}
