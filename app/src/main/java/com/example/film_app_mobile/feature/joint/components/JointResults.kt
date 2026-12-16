package com.example.film_app_mobile.feature.joint.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.film_app_mobile.R
import com.example.film_app_mobile.ads.StickyBanner
import com.example.film_app_mobile.components.JointButton
import com.example.film_app_mobile.components.NavigationArrow
import com.example.film_app_mobile.components.Poster
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.core.network.dto.JointDecisionDto
import com.example.film_app_mobile.core.network.dto.JointRoomDto
import com.example.film_app_mobile.core.resources.russianQuantity
import com.example.film_app_mobile.feature.joint.JointViewModel
import com.example.film_app_mobile.feature.joint.state.JointSheet
import com.example.film_app_mobile.feature.joint.state.JointState

@Composable
internal fun JointResults(
    state: JointState,
    room: JointRoomDto,
    vm: JointViewModel,
    showAds: Boolean,
    offline: Boolean,
    back: () -> Unit,
    next: () -> Unit,
) {
    val finished = room.status == "COMPLETED"
    val stats = room.stats
    val count = stats?.matches ?: room.matches.size
    val answers = remember(room.decisions) { room.decisions.associateBy { it.filmId } }
    val partnerDone = answers.values.count { it.partnerDecision != null }
    val canStart = finished && room.creator
    Scaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = back, modifier = Modifier.background(AppTheme.colors.surface, CircleShape)) {
                    NavigationArrow(back = true, description = stringResource(R.string.nav_back))
                }
                AppText(
                    stringResource(R.string.joint_close),
                    Modifier.clickable(enabled = !state.busy, role = Role.Button) { vm.present(JointSheet.CLOSE) }
                        .padding(vertical = 12.dp),
                    style = AppTheme.typography.button,
                    color = AppTheme.colors.swipeDislike,
                )
            }
        },
        bottomBar = {
            Column {
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(AppTheme.colors.border))
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (offline) JointNote(stringResource(R.string.joint_offline))
                    else if (room.partner?.online != true) JointNote(stringResource(R.string.joint_partner_away))
                    if (state.sheet == null) state.error?.let { JointNote(stringResource(it), AppTheme.colors.swipeDislike) }
                    if (canStart) {
                        JointButton(
                            R.string.joint_next,
                            enabled = !state.busy && !offline && room.partner?.online == true,
                            click = next,
                        )
                    }
                    JointButton(R.string.joint_matches, secondary = canStart, enabled = !state.busy && !offline) {
                        vm.matches()
                    }
                    if (finished && !room.creator) JointNote(stringResource(R.string.joint_wait_for_host))
                }
                if (showAds && finished) StickyBanner()
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppText(
                        when {
                            !finished -> stringResource(R.string.joint_finished)
                            count == 0 -> stringResource(R.string.joint_zero_title)
                            else -> LocalContext.current.russianQuantity(R.plurals.joint_match_count, count)
                        },
                        Modifier.fillMaxWidth(),
                        style = AppTheme.typography.title.copy(fontSize = 28.sp, lineHeight = 34.sp),
                        textAlign = TextAlign.Center,
                        color = if (count > 0) AppTheme.colors.swipeLike else AppTheme.colors.textPrimary,
                    )
                    JointNote(
                        when {
                            !finished -> stringResource(R.string.joint_wait_progress, partnerDone, room.total)
                            count == 0 -> stringResource(R.string.joint_zero_note)
                            else -> stringResource(R.string.joint_complete)
                        }
                    )
                }
            }
            item {
                Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Score(
                        state.login,
                        stats?.myYes ?: answers.values.count { it.decision == "WILL_WATCH" },
                        stats?.myNo ?: answers.values.count { it.decision == "WONT_WATCH" },
                    )
                    Score(
                        room.partner?.login.orEmpty(),
                        stats?.partnerYes ?: answers.values.count { it.partnerDecision == "WILL_WATCH" },
                        stats?.partnerNo ?: answers.values.count { it.partnerDecision == "WONT_WATCH" },
                    )
                }
            }
            item {
                AppText(
                    stringResource(
                        if (state.type == ContentType.SERIES) R.string.joint_round_series else R.string.joint_round_cards
                    ),
                    style = AppTheme.typography.title,
                )
            }
            items(room.cards, key = { it.id }) { film ->
                ChoiceRow(film, answers[film.id]) { vm.showDetail(film) }
            }
        }
    }
}

@Composable
private fun RowScope.Score(login: String, yes: Int, no: Int) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.weight(1f).background(AppTheme.colors.surface, shape)
            .border(1.dp, AppTheme.colors.border, shape).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(56.dp).background(AppTheme.colors.accent.copy(alpha = .14f), CircleShape)
                .border(2.dp, AppTheme.colors.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AppText(login.take(1).uppercase(), style = AppTheme.typography.title, color = AppTheme.colors.accent)
        }
        AppText(
            stringResource(R.string.profile_handle, login),
            style = AppTheme.typography.button, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Total(true, yes)
            Total(false, no)
        }
    }
}

@Composable
private fun Total(yes: Boolean, count: Int) {
    val tint = if (yes) AppTheme.colors.swipeLike else AppTheme.colors.swipeDislike
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            painterResource(if (yes) R.drawable.decision_heart else R.drawable.decision_cross),
            stringResource(if (yes) R.string.joint_yes else R.string.joint_no),
            Modifier.size(16.dp),
            tint = tint,
        )
        AppText(count.toString(), style = AppTheme.typography.button, color = tint)
    }
}

@Composable
private fun ChoiceRow(film: FilmDto, answer: JointDecisionDto?, open: () -> Unit) {
    val match = answer?.match == true
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (match) AppTheme.colors.swipeLike.copy(alpha = .12f) else AppTheme.colors.surface)
            .border(1.dp, if (match) AppTheme.colors.swipeLike else AppTheme.colors.border, shape)
            .clickable(onClick = open).padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(44.dp, 66.dp).clip(RoundedCornerShape(8.dp))) {
            Poster(film.posterUrl, Modifier.fillMaxSize(), androidx.compose.ui.layout.ContentScale.Crop)
        }
        Column(Modifier.weight(1f)) {
            AppText(film.title, style = AppTheme.typography.button, maxLines = 2, overflow = TextOverflow.Ellipsis)
            AppText(
                stringResource(
                    when {
                        match -> R.string.joint_confirmed
                        answer?.partnerDecision == null -> R.string.joint_pending
                        answer.decision == answer.partnerDecision -> R.string.joint_skip_both
                        else -> R.string.joint_different
                    }
                ),
                style = AppTheme.typography.caption,
                color = if (match) AppTheme.colors.swipeLike else AppTheme.colors.textSecondary,
            )
        }
        VoteIcon(answer?.decision)
        VoteIcon(answer?.partnerDecision)
    }
}

@Composable
private fun VoteIcon(decision: String?) {
    val (icon, label, color) = when (decision) {
        "WILL_WATCH" -> Triple(R.drawable.decision_heart, R.string.joint_yes, AppTheme.colors.swipeLike)
        "WONT_WATCH" -> Triple(R.drawable.decision_cross, R.string.joint_no, AppTheme.colors.swipeDislike)
        else -> Triple(R.drawable.material_schedule, R.string.joint_pending, AppTheme.colors.textSecondary)
    }
    Icon(
        painterResource(icon), stringResource(label),
        Modifier.size(32.dp).background(color.copy(alpha = .16f), CircleShape).padding(8.dp),
        tint = color,
    )
}
