package com.example.film_app_mobile.core.dataStore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.dto.FilmDto
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.jointPreferences by preferencesDataStore("joint_matches")

// Compatibility with servers that remove the room and all its decisions on close.
// Keep only confirmed matches. No images, codes, partner names or undecided cards.
internal class JointMatchStore(context: Context, private val namespace: String) {
    private val store = context.jointPreferences
    private val json = Json { ignoreUnknownKeys = true }

    private fun key(owner: Long, type: String) = stringPreferencesKey("${namespace}_${owner}_$type")

    private fun decode(raw: String?): List<FilmDto> {
        if (raw == null) return emptyList()
        return try {
            json.decodeFromString<List<FilmDto>>(raw)
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    suspend fun save(owner: Long?, type: String, matches: List<FilmDto>) {
        if (owner == null || matches.isEmpty()) return
        val key = key(owner, type)
        try {
            store.edit { prefs ->
                val previous = decode(prefs[key])
                val ids = previous.mapTo(hashSetOf()) { it.id }
                val added = matches.filter { ids.add(it.id) }.map {
                    it.copy(contentType = type, personPhotos = emptyMap(), watchOnline = null, viewerRating = null)
                }
                if (added.isNotEmpty()) prefs[key] = json.encodeToString(added + previous)
            }
        } catch (_: IOException) {
            // A local write failure cannot undo a confirmed vote. The next snapshot retries.
        }
    }

    suspend fun read(owner: Long?, type: ContentType): List<FilmDto> = withContext(Dispatchers.IO) {
        if (owner == null) return@withContext emptyList()
        try {
            decode(store.data.first()[key(owner, type.apiKey)])
        } catch (_: IOException) {
            emptyList()
        }
    }

    suspend fun clear(owner: Long, type: ContentType) {
        store.edit { prefs -> prefs.remove(key(owner, type.apiKey)) }
    }

    suspend fun clear(owner: Long?) {
        if (owner == null) return
        store.edit { prefs -> ContentType.entries.forEach { prefs.remove(key(owner, it.apiKey)) } }
    }
}
