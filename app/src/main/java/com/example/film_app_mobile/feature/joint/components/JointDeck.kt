package com.example.film_app_mobile.feature.joint.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.deck.DeckCarousel
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.network.dto.JointRoomDto
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.feature.joint.state.JointSheet
import com.example.film_app_mobile.feature.joint.state.JointState
import kotlin.math.abs

@Composable
internal fun JointDeck(
    state: JointState,
    room: JointRoomDto,
    vm: JointViewModel,
    back: () -> Unit,
) {
    val pack = state.catalog?.packs?.find { it.id == room.packId }
    val decided = remember(room.decisions) {
        room.decisions.filter { it.decision != null }.mapTo(mutableSetOf()) { it.filmId }
    }
    val cards = remember(room.cards, decided) {
        room.cards.asSequence().filterNot { it.id in decided }.take(3).map { it.ui() }.toList()
    }
    var drag by remember(cards.firstOrNull()?.id) { mutableFloatStateOf(0f) }
    val background = lerp(
        AppTheme.colors.background,
        if (drag > 0) AppTheme.colors.swipeLike else AppTheme.colors.swipeDislike,
        abs(drag).coerceAtMost(1f) * .28f,
    )
    Scaffold(
        containerColor = background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Box(Modifier.background(AppTheme.colors.background).statusBarsPadding()) {
                AppTopBar(
                    title = pack?.title ?: stringResource(R.string.joint_mix),
                    subtitle = stringResource(R.string.deck_progress, decided.size + 1, room.total),
                    background = AppTheme.colors.background,
                    back = back,
                    action = {
                        Row(
                            Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable(enabled = !state.busy) { vm.matches() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.decision_heart),
                                stringResource(R.string.joint_matches),
                                Modifier.size(20.dp),
                                tint = AppTheme.colors.holidayBadge,
                            )
                            AppText(room.matches.size.toString(), style = AppTheme.typography.button)
                        }
                        IconButton(
                            enabled = !state.busy,
                            onClick = { vm.present(JointSheet.CLOSE) },
                        ) {
                            Icon(
                                painterResource(R.drawable.sheet_x),
                                stringResource(R.string.joint_close),
                                tint = AppTheme.colors.textSecondary,
                            )
                        }
                    },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.sheet == null) {
                state.error?.let { JointNote(stringResource(it), AppTheme.colors.swipeDislike) }
            }
            DeckCarousel(
                cards = cards,
                busy = !state.canVote,
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("swipe-deck"),
                type = state.type,
                premium = pack?.premium == true,
                horizontalOnly = true,
                progress = { drag = it },
                openDetail = { id -> vm.showDetail(room.cards.firstOrNull { it.id == id }) },
            ) { film, decision, reject ->
                vm.vote(film.id, decision, reject)
            }
        }
    }
}
