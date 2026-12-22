package com.example.film_app_mobile.data.session

import com.example.film_app_mobile.core.models.Catalog
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Pack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal data class CatalogKey(val owner: Long, val type: ContentType)

internal data class Snapshot(val catalog: Catalog, val etag: String?)

internal class CatalogStore {
    private val snapshots = MutableStateFlow<Map<CatalogKey, Snapshot>>(emptyMap())
    private val pending = MutableStateFlow<Set<Pair<CatalogKey, Long>>>(emptySet())

    fun observe(key: CatalogKey) = snapshots.map { it[key]?.catalog }.distinctUntilChanged()

    fun pending(key: CatalogKey) = pending.map { ids ->
        ids.filter { it.first == key }.mapTo(mutableSetOf()) { it.second }
    }.distinctUntilChanged()

    operator fun get(key: CatalogKey) = snapshots.value[key]

    operator fun set(key: CatalogKey, snapshot: Snapshot) {
        snapshots.update { it + (key to snapshot) }
    }

    fun replace(key: CatalogKey, pack: Pack) {
        val cached = get(key) ?: return
        val packs = cached.catalog.packs.map { if (it.id == pack.id) pack else it }
        set(key, cached.copy(catalog = cached.catalog.copy(packs = packs)))
    }

    suspend fun withPending(key: CatalogKey, id: Long, block: suspend () -> Unit) {
        val pack = key to id
        while (true) {
            val current = pending.value
            if (pack in current) return
            if (pending.compareAndSet(current, current + pack)) break
        }
        try {
            block()
        } finally {
            pending.update { it - pack }
        }
    }

    fun clear() {
        snapshots.value = emptyMap()
        pending.value = emptySet()
    }
}
