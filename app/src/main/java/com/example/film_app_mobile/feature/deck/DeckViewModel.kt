package com.example.film_app_mobile.feature.deck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.Catalog
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.PackMode
import com.example.film_app_mobile.core.models.RewardVideoResult
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.feature.deck.state.DeckReward
import com.example.film_app_mobile.feature.deck.state.DeckState
import com.example.film_app_mobile.presentation.ScreenRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PersonalPageLimit = 25

@HiltViewModel
internal class DeckViewModel @Inject constructor(
    private val repo: SectionRepository,
    private val profiles: ProfileRepository,
    private val contentTypeStore: ContentTypeDataStore,
) : ViewModel() {

    private val _viewState = MutableStateFlow(DeckState())
    val viewState: StateFlow<DeckState> = _viewState.asStateFlow()

    val request =
        ScreenRequest(viewModelScope) { status -> _viewState.update { it.copy(request = status) } }

    fun open(deck: DeckSource, startReward: Boolean = false) {
        if (viewState.value.deck == deck) return
        prefetch?.cancel()
        request.reset()
        _viewState.value = DeckState(deck = deck)
        request.run(autoRetry = true) {
            val type = contentTypeStore.selection.first()
            _viewState.update { it.copy(contentType = type) }
            refresh(deck, startReward)
            prefetchIfNeeded()
        }
    }

    fun dismissDetails() {
        _viewState.update { it.copy(detail = null) }
    }

    fun details(
        type: ContentType,
        id: Long
    ) = request.run(autoRetry = true) {
        val film = repo.card(
            type = type,
            id = id
        )

        _viewState.update { it.copy(detail = film) }
    }

    fun rate(
        id: Long,
        value: Int?
    ) = request.run {
        val previous = viewState.value.detail

        _viewState.update { state ->
            state.copy(
                detail = state.detail?.let { if (it.id == id) it.copy(viewerRating = value) else it }
            )
        }

        try {
            repo.rate(
                type = viewState.value.contentType,
                id = id,
                value = value
            )
        } catch (e: Exception) {
            _viewState.update { it.copy(detail = previous) }
            throw e
        }
    }

    private suspend fun refresh(deck: DeckSource, startReward: Boolean) {
        if (deck == DeckSource.Personal) {
            syncPersonal(
                type = viewState.value.contentType,
                startReward = startReward,
                openTraining = !startReward,
            )
        } else {
            val response = repo.catalog(type = viewState.value.contentType)
            val remaining = when (deck) {
                is DeckSource.Periodic ->
                    response.sections.find { it.key == deck.period.name }?.availableCount

                is DeckSource.Editorial ->
                    response.packs.find { it.id == deck.packId }?.availableCount

                DeckSource.Personal -> null
            }

            _viewState.update {
                it.copy(
                    catalog = response,
                    openingCount = it.openingCount ?: remaining?.takeIf { count -> count > 0 },
                )
            }

            page(
                type = viewState.value.contentType,
                deck = deck,
                after = null
            )
        }
    }

    private suspend fun syncPersonal(
        type: ContentType,
        startReward: Boolean = false,
        openTraining: Boolean = false,
    ) {
        val catalog = repo.catalog(type)
        val section = catalog.sections.firstOrNull { it.key == "FOR_YOU" }
        // open=true создаёт учебную колоду. Только явный вход с главной
        // может начать знакомство, даже если после свайпов снова пришёл NEEDS_SELECTION.
        val intro = openTraining && section?.state == "NEEDS_SELECTION"
        val ready = section?.state == "READY" && section.availableCount > 0

        if (!intro && !ready) {
            finishPersonal(
                catalog = catalog,
                unlock = section?.state == "EXHAUSTED" && catalog.recommendations?.rewardAvailable == true,
                startReward = startReward,
            )
            return
        }

        // Версия курсора меняется с каждым решением. Запрашиваем всю текущую
        // порцию (до 25), сохраняя поддержку nextCursor для неполных страниц.
        val page = repo.page(
            type = type,
            path = repo.deckPath(DeckSource.Personal),
            status = null,
            cursor = null,
            open = intro,
            limit = if (intro) 10 else PersonalPageLimit,
        )
        if (page.items.isEmpty()) {
            // Между каталогом и страницей последнее решение могло прийти с другого устройства.
            if (page.state != "EXHAUSTED") throw RequestFailure(R.string.server_error)
            val latest = if (page.rewardAvailable == null) repo.catalog(type) else catalog
            finishPersonal(
                catalog = latest,
                unlock = page.rewardAvailable ?: (latest.recommendations?.rewardAvailable == true),
                startReward = startReward,
            )
            return
        }

        _viewState.update { state ->
            val newBatch = state.reward == DeckReward.REFILLING || state.personalRemaining == 0L
            state.copy(
                catalog = catalog,
                cards = page.items,
                cursor = page.nextCursor,
                training = intro || page.onboarding || catalog.recommendations?.onboarding == true,
                personalRemaining = if (intro) page.items.size.toLong() else section.availableCount,
                decisions = if (newBatch) emptyMap() else state.decisions,
                previous = if (newBatch) null else state.previous,
                batch = if (newBatch) state.batch + 1 else state.batch,
                reward = null,
            )
        }
    }

    private fun finishPersonal(catalog: Catalog, unlock: Boolean, startReward: Boolean) {
        // Если каталог ещё не отразил принятую награду, повторяем только чтение.
        if (unlock && viewState.value.reward == DeckReward.REFILLING) {
            throw RequestFailure(R.string.server_error)
        }
        val playVideo = startReward && unlock
        _viewState.update {
            it.copy(
                catalog = catalog,
                cards = emptyList(),
                completed = !playVideo,
                cursor = null,
                personalRemaining = 0,
                reward = if (playVideo) DeckReward.VIDEO else null,
            )
        }
    }

    fun watchReward() {
        val state = viewState.value
        if (!state.request.busy && state.reward?.canWatch == true) {
            _viewState.update { it.copy(reward = DeckReward.VIDEO) }
        }
    }

    fun finishReward(result: RewardVideoResult) {
        val state = viewState.value
        if (state.reward != DeckReward.VIDEO) return
        when (result) {
            RewardVideoResult.Unavailable -> _viewState.update { it.copy(reward = DeckReward.UNAVAILABLE) }
            RewardVideoResult.Skipped -> _viewState.update { it.copy(reward = DeckReward.SKIPPED) }
            is RewardVideoResult.Earned -> {
                _viewState.update { it.copy(reward = DeckReward.SAVING) }
                request.run {
                    // Повтор POST использует тот же eventId. После 204 повторяем только чтение.
                    repo.deckReward(state.contentType, result.eventId)
                    _viewState.update { it.copy(reward = DeckReward.REFILLING) }
                    request.continueWith { syncPersonal(state.contentType) }
                }
            }
        }
    }

    private var prefetch: Job? = null

    private fun prefetchIfNeeded() {
        val state = viewState.value
        val deck = state.deck ?: return
        val cursor = state.cursor ?: return
        if (state.cards.size !in 1..3 || prefetch?.isActive == true) return
        prefetch = viewModelScope.launch {
            try {
                page(state.contentType, deck, cursor)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Сам курсор не менялся. Когда очередь закончится, дочитаем
                // страницу через ScreenRequest с возможностью повтора.
            }
        }
    }

    private suspend fun page(
        type: ContentType,
        deck: DeckSource,
        after: String?,
    ) {
        val key = (deck as? DeckSource.Editorial)?.let {
            repo.packKey(type, it.packId, PackMode.SWIPE)
        }
        if (after != null && key != viewState.value.packKey) {
            throw RequestFailure(R.string.content_unavailable)
        }
        val result = try {
            repo.page(
                type = type,
                path = repo.deckPath(deck),
                status = null,
                cursor = after,
                shuffle = deck != DeckSource.Personal,
                limit = if (deck == DeckSource.Personal) PersonalPageLimit else 10,
            )
        } catch (e: RequestFailure) {
            if (e.messageId == R.string.premium_required) {
                _viewState.update { it.copy(cards = emptyList(), cursor = null) }
                profiles.fresh()
                repo.catalog(type)
            }
            throw e
        }
        currentCoroutineContext().ensureActive()
        _viewState.update { state ->
            if (state.deck != deck || state.cursor != after || state.contentType != type) {
                return@update state
            }
            // Список мог измениться, пока загружалась страница. Не возвращаем
            // уже оценённые карточки из старого снимка очереди.
            val incoming = result.items.filterNot { it.id in state.decisions }
            val existing = if (result.restarted && incoming.isNotEmpty()) emptyList() else state.cards
            state.copy(
                packKey = key,
                cards = (existing + incoming).distinctBy { it.id },
                cursor = result.nextCursor?.takeUnless { it == after },
            )
        }
    }

    private suspend fun advance(type: ContentType, deck: DeckSource) {
        if (viewState.value.cards.isEmpty()) {
            prefetch?.join()
            while (viewState.value.cards.isEmpty()) {
                val cursor = viewState.value.cursor ?: break
                page(type, deck, cursor)
            }
            if (viewState.value.cards.isEmpty()) {
                // После последнего PUT бесплатная колода сразу закрывается.
                // Каталог обновит главная. Для Premium сервер может сразу дать новую порцию.
                val continuePersonal = deck == DeckSource.Personal &&
                    (viewState.value.personalRemaining != 0L || profiles.changes.first()?.premium == true)
                if (continuePersonal) {
                    syncPersonal(type)
                } else {
                    _viewState.update { it.copy(completed = true) }
                }
            }
        }
        prefetchIfNeeded()
    }

    fun undo() {
        val state = viewState.value
        val id = state.previous?.id ?: return
        val deck = state.deck ?: return
        if (!state.request.busy && id in state.decisions) {
            choose(state.contentType, deck, id, null)
        }
    }

    fun choose(
        type: ContentType,
        deck: DeckSource,
        id: Long,
        target: String?,
        reject: () -> Unit = {},
    ) {
        val current = viewState.value
        if (current.request.busy || current.deck != deck || current.contentType != type ||
            (target == null && current.previous?.id != id) ||
            (target != null && current.cards.firstOrNull()?.id != id)
        ) return reject()

        if (target == null) prefetch?.cancel()
        request.run {
            try {
                repo.decide(
                    type = type,
                    id = id,
                    status = target
                )
            } catch (e: Exception) {
                reject()
                throw e
            }

            _viewState.update { state ->
                state.copy(
                    detail = null,
                    previous = if (target == null) null else state.cards.find { it.id == id },
                    cards = if (target == null) {
                        listOfNotNull(state.previous) + state.cards.filterNot { it.id == id }
                    } else state.cards.filterNot { it.id == id },
                    completed = false,
                    personalRemaining = state.personalRemaining?.let {
                        if (target == null) it + 1 else (it - 1).coerceAtLeast(0)
                    },
                    decisions =
                        if (target == null) state.decisions - id
                        else state.decisions + (id to target),
                )
            }

            request.continueWith {
                if (target == null && deck != DeckSource.Personal) {
                    val restored = viewState.value.cards
                    val first =
                        repo.page(
                            type = type,
                            path = repo.deckPath(deck = deck),
                            status = null,
                            cursor = null,
                            previous = restored,
                            shuffle = true
                        )

                    _viewState.update { state ->
                        state.copy(
                            cards = (restored + first.items).distinctBy { it.id },
                            cursor = first.nextCursor,
                        )
                    }
                } else {
                    advance(type, deck)
                }
            }
        }
    }
}
