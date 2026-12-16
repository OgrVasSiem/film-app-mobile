package com.example.film_app_mobile.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.film_app_mobile.BuildConfig
import com.example.film_app_mobile.R
import com.example.film_app_mobile.components.AppAlertDialog
import com.example.film_app_mobile.components.AppTopBar
import com.example.film_app_mobile.components.CatalogDeadline
import com.example.film_app_mobile.components.ContentSlot
import com.example.film_app_mobile.components.ContentTypeSwitch
import com.example.film_app_mobile.components.RequestFeedback
import com.example.film_app_mobile.components.StreakDialog
import com.example.film_app_mobile.core.designsystem.component.AppText
import com.example.film_app_mobile.core.designsystem.theme.AppTheme
import com.example.film_app_mobile.feature.joint.JointEntry
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.Period
import com.example.film_app_mobile.feature.home.botomSheets.HomeFilmSheet
import com.example.film_app_mobile.feature.home.components.DailyRecommendation
import com.example.film_app_mobile.feature.home.components.EditorialRecommendations
import com.example.film_app_mobile.feature.home.components.HomeDaily
import com.example.film_app_mobile.feature.home.components.HomeStreakBadge
import com.example.film_app_mobile.feature.home.components.SectionsForYou
import com.example.film_app_mobile.feature.home.state.HomeState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.drop

@Composable
internal fun HomeScreen(
    open: (DeckSource) -> Unit,
    openPremium: () -> Unit,
    openDailyPremium: () -> Unit = openPremium,
    openLater: () -> Unit = {},
    invitation: String?,
    consumed: () -> Unit,
    openJoint: (ContentType) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()

    key(state.contentType) {
        HomeScreenContent(
            open = open,
            openPremium = openPremium,
            openDailyPremium = openDailyPremium,
            openLater = openLater,
            invitation = invitation,
            consumed = consumed,
            openJoint = openJoint,
            viewModel = viewModel,
            state = state,
        )
    }
}

@Composable
private fun HomeScreenContent(
    open: (DeckSource) -> Unit,
    openPremium: () -> Unit,
    openDailyPremium: () -> Unit,
    openLater: () -> Unit,
    invitation: String?,
    consumed: () -> Unit,
    openJoint: (ContentType) -> Unit,
    viewModel: HomeViewModel,
    state: HomeState,
) {
    val type = state.contentType ?: ContentType.FILM
    var showStreak by remember { mutableStateOf(false) }
    var exhausted by remember { mutableStateOf<Period?>(null) }
    var completedPack by
        remember { mutableStateOf<com.example.film_app_mobile.core.network.dto.PackDto?>(null) }

    LifecycleResumeEffect(viewModel, type) {
        viewModel.load(type)
        onPauseOrDispose {}
    }

    LaunchedEffect(viewModel, type) {
        viewModel.changes.drop(1).collect {
            viewModel.viewState.first { !it.request.busy }
            viewModel.load(type)
        }
    }

    val deadlines =
        state.catalog?.sections.orEmpty().mapNotNull { section ->
            section.nextRefreshAt.takeIf {
                section.key != "EDITORIAL" && (section.key != "FOR_YOU" || section.state == "EXHAUSTED")
            }
        } + listOfNotNull(state.single?.nextRefreshAt)
    deadlines.distinct().forEach { deadline ->
        key(deadline) {
            val personal = state.catalog?.sections?.any {
                it.key == "FOR_YOU" && it.state == "EXHAUSTED" && it.nextRefreshAt == deadline
            } == true
            CatalogDeadline(deadline, retryStale = personal) {
                viewModel.viewState.first { !it.request.busy }
                viewModel.load(type)
            }
        }
    }

    RequestFeedback(state.request, viewModel.request::retry, state.catalog != null) {
        HomeFilmSheet(
            type = type,
            film = state.detail,
            decide = { id, target -> viewModel.choose(type, id, target) },
            rate = { id, value -> viewModel.rate(type, id, value) },
        ) {
            viewModel.dismissDetails()
        }

        Scaffold(
            containerColor = AppTheme.colors.background,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.app_name),
                    action = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            (state.laterCount ?: 0L).takeIf { it > 0 }?.let { count ->
                                LaterBadge(count = count, onClick = openLater)
                            }
                            state.streak?.let {
                                HomeStreakBadge(
                                    days = it,
                                    modifier = Modifier.padding(end = 12.dp),
                                    onClick = { showStreak = true },
                                )
                            }
                        }
                    },
                )
            },
        ) { pad ->
            Column(
                modifier =
                    Modifier.verticalScroll(rememberScrollState())
                        .fillMaxSize()
                        .padding(pad)
                        .padding(horizontal = 12.dp)
            ) {
                ContentTypeSwitch(type = type, switch = viewModel::selectContentType)

                val sections = state.catalog?.sections?.associateBy { it.key } ?: mapOf()

                DailyRecommendation(
                    single = state.single,
                    onClickDetails = { type, id -> viewModel.details(type = type, id = id) },
                    contentType = type,
                    busy = state.catalog == null || state.request.busy,
                    mood = state.mood,
                    onMood = { viewModel.selectMood(type, it) },
                    onClickChoose = { type, id, target ->
                        viewModel.choose(type = type, id = id, target = target)
                    },
                )

                Spacer(modifier = Modifier.height(20.dp))

                JointEntry(type, invitation, consumed, openJoint, openPremium)

                Spacer(Modifier.height(20.dp))

                AppText(
                    text = stringResource(R.string.home_daily),
                    style = AppTheme.typography.title,
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(Period.entries, key = { it.name }) { period ->
                        val section = sections[period.name]
                        HomeDaily(
                            type = type,
                            period = period,
                            open = open,
                            section = section,
                            onExhausted = {
                                if (state.hasPremium == false) openDailyPremium()
                                else exhausted = period
                            },
                        )
                    }
                }

                sections["FOR_YOU"]?.let { section ->
                    SectionsForYou(
                        posters = state.previewPosters[section.key].orEmpty(),
                        section = section,
                        modifier = Modifier.padding(top = 24.dp),
                        open = open,
                        premium = state.hasPremium != false,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                EditorialRecommendations(
                    state.catalog?.packs.orEmpty().filter {
                        BuildConfig.PREMIUM_ENABLED || !it.locked
                    },
                    pending = state.catalog == null,
                ) { pack ->
                    if (pack.isCompleted) completedPack = pack
                    else if (pack.locked) openPremium()
                    else open(DeckSource.Editorial(pack.id))
                }
            }
        }
    }
    if (showStreak)
        state.streak?.let { StreakDialog(it, state.weekActivity) { showStreak = false } }
    exhausted?.let {
        AppAlertDialog(
            stringResource(R.string.exhausted_title),
            stringResource(R.string.exhausted_body),
            icon = R.drawable.material_check_circle,
            iconTint = AppTheme.colors.swipeLike,
            dismiss = { exhausted = null },
        )
    }
    completedPack?.let {
        AppAlertDialog(
            stringResource(R.string.exhausted_title),
            stringResource(R.string.exhausted_body),
            icon = R.drawable.pack_medal,
            iconTint = androidx.compose.ui.graphics.Color.Unspecified,
            dismiss = { completedPack = null },
        )
    }
}

@Composable
private fun LaterBadge(count: Long, onClick: () -> Unit) {
    Row(
        Modifier.padding(end = 8.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(AppTheme.colors.later.copy(alpha = .15f))
            .border(1.dp, AppTheme.colors.later.copy(alpha = .25f), RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painterResource(R.drawable.material_schedule),
            stringResource(R.string.later_badge_cd),
            Modifier.size(18.dp),
            tint = AppTheme.colors.later,
        )
        AppText(
            if (count > 99) "99+" else count.toString(),
            style = AppTheme.typography.cardTitle,
            color = AppTheme.colors.later,
        )
    }
}

@Composable
internal fun HomePreview() {
    Column(Modifier.fillMaxSize().background(AppTheme.colors.background)) {
        AppTopBar(title = stringResource(R.string.app_name))
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppText(stringResource(R.string.home_daily), style = AppTheme.typography.title)
            ContentSlot(Modifier.height(160.dp))
            ContentSlot(Modifier.height(240.dp))
        }
    }
}
