package com.example.film_app_mobile

import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.core.models.credits
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class FilmCreditsTest {
    private val card = """{"id":1,"title":"Test","description":"","posterUrl":null,"year":null,
        "director":"First Director, Second Director","actors":["A","B","C","D","E","Extra"],
        "durationMinutes":null,"genres":[]}"""

    @Test
    fun filmsAndSeriesMatchPhotosByNameAndKeepCreditOrder() {
        for (type in listOf("films", "series")) {
            val payload = card.dropLast(1) + ""","contentType":"$type",
                "personPhotos":{"E":"https://media.test/e","First Director":"/api/media/first","A":"/api/media/a"}}"""
            val credits = Json.decodeFromString<FilmDto>(payload).ui().credits()
            assertEquals(listOf("First Director", "Second Director", "A", "B", "C", "D", "E"), credits.map { it.name })
            assertEquals(listOf("First Director", "Second Director"), credits.filter { it.isDirector }.map { it.name })
            assertEquals("/api/media/first", credits.first().photoUrl)
            assertNull(credits[1].photoUrl)
            assertEquals("/api/media/a", credits[2].photoUrl)
            assertEquals("https://media.test/e", credits.last().photoUrl)
        }
    }

    @Test
    fun missingPhotosAndAnActorWhoAlsoDirected() {
        val legacy = Json.decodeFromString<FilmDto>(card).ui()
        assertTrue(legacy.credits().all { it.photoUrl == null })
        val film = legacy.copy(director = "A", actors = listOf(" ", "A", "B"))
        assertEquals(listOf("A", "B"), film.credits().map { it.name })
        assertTrue(film.credits().first().isDirector)
        assertTrue(film.copy(director = null, actors = emptyList()).credits().isEmpty())
    }
}
