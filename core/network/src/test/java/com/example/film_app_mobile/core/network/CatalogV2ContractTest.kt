package com.example.film_app_mobile.core.network

import com.example.film_app_mobile.core.network.api.SectionApi
import com.example.film_app_mobile.core.network.dto.RatingBody
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogV2ContractTest {
    private val bearer = "Bearer test"

    @Test
    fun pickSendsMoodQueryAndParsesNewFields() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val sections = retrofit(server).create(SectionApi::class.java)

            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"film":null,"source":"DISCOVERY","completedToday":false,
                           "mood":"GRIPPING","becauseFilm":"Достать ножи"}"""
                    )
                    .build()
            )
            val pick = sections.pick("films/recommendations/film", bearer, "GRIPPING")
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/api/films/recommendations/film", request.url.encodedPath)
            assertEquals("mood=GRIPPING", request.url.encodedQuery)
            assertEquals("GRIPPING", pick.mood)
            assertEquals("Достать ножи", pick.becauseFilm)

            // Без настроения параметр не добавляется, новые поля отсутствуют — деградация.
            server.enqueue(
                MockResponse.Builder()
                    .body("""{"film":null,"source":"DISCOVERY","completedToday":false}""")
                    .build()
            )
            val plain = sections.pick("films/recommendations/film", bearer, null)
            assertNull(server.takeRequest().url.encodedQuery)
            assertNull(plain.mood)
            assertNull(plain.becauseFilm)
        }
    }

    @Test
    fun cardParsesUserAndViewerRatings() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val sections = retrofit(server).create(SectionApi::class.java)

            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"id":41,"contentType":"series","title":"Пример","description":"",
                           "posterUrl":null,"year":2025,"director":null,"actors":[],
                           "durationMinutes":24,"genres":[],
                           "userRating":{"value":4.5,"votes":12},"viewerRating":5}"""
                    )
                    .build()
            )
            val card = sections.card("series/cards/41", bearer)
            server.takeRequest()
            assertEquals(4.5, card.userRating?.value ?: 0.0, 0.0001)
            assertEquals(12L, card.userRating?.votes)
            assertEquals(5, card.viewerRating)

            // Старый бэкенд: поля отсутствуют — null, парсинг не падает.
            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"id":7,"title":"Старый","description":"","posterUrl":null,"year":null,
                           "director":null,"actors":[],"durationMinutes":null,"genres":[]}"""
                    )
                    .build()
            )
            val legacy = sections.card("films/cards/7", bearer)
            server.takeRequest()
            assertNull(legacy.userRating)
            assertNull(legacy.viewerRating)
        }
    }

    @Test
    fun ratingsPutAndDelete() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val sections = retrofit(server).create(SectionApi::class.java)

            server.enqueue(MockResponse.Builder().code(204).build())
            sections.rate("films/ratings/9", bearer, RatingBody(4))
            val put = server.takeRequest()
            assertEquals("PUT", put.method)
            assertEquals("/api/films/ratings/9", put.url.encodedPath)
            assertEquals(bearer, put.headers["Authorization"])
            assertEquals("""{"rating":4}""", put.body?.utf8())

            server.enqueue(MockResponse.Builder().code(204).build())
            sections.reset("films/ratings/9", bearer)
            val delete = server.takeRequest()
            assertEquals("DELETE", delete.method)
            assertEquals("/api/films/ratings/9", delete.url.encodedPath)
        }
    }

    @Test
    fun libraryOverviewParsesLaterSection() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val sections = retrofit(server).create(SectionApi::class.java)

            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"sections":{"WILL_WATCH":{"totalCount":1,"items":[]},
                           "WONT_WATCH":{"totalCount":0,"items":[]},
                           "WATCHED":{"totalCount":2,"items":[]},
                           "LATER":{"totalCount":3,"items":[]}}}"""
                    )
                    .build()
            )
            val overview = sections.overview("films/library/overview", bearer)
            server.takeRequest()
            assertEquals(3L, overview.sections["LATER"]?.totalCount)
        }
    }

    private fun retrofit(server: MockWebServer) =
        NetworkStack(NetworkConfig(server.url("/api/").toString(), allowCleartext = true)).retrofit
}
