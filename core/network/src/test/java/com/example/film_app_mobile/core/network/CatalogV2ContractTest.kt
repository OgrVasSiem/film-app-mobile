package com.example.film_app_mobile.core.network

import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.api.SectionApi
import com.example.film_app_mobile.core.network.dto.DeckRewardDto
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
                           "userRating":{"value":8.5,"votes":12},"viewerRating":9}"""
                    )
                    .build()
            )
            val card = sections.card("series/cards/41", bearer)
            server.takeRequest()
            assertEquals(8.5, card.userRating?.value ?: 0.0, 0.0001)
            assertEquals(12L, card.userRating?.votes)
            assertEquals(9, card.viewerRating)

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
            sections.rate("films/ratings/9", bearer, RatingBody(7))
            val put = server.takeRequest()
            assertEquals("PUT", put.method)
            assertEquals("/api/films/ratings/9", put.url.encodedPath)
            assertEquals(bearer, put.headers["Authorization"])
            assertEquals("""{"rating":7}""", put.body?.utf8())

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

    @Test
    fun personalDeckOnboardingContract() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val sections = retrofit(server).create(SectionApi::class.java)

            // Колода без open: сервер не создаёт её и возвращает NEEDS_SELECTION.
            server.enqueue(
                MockResponse.Builder()
                    .body("""{"state":"NEEDS_SELECTION","items":[],"onboarding":true}""")
                    .build()
            )
            val peek = sections.page("films/recommendations/deck", bearer, 10, null, null)
            assertNull(server.takeRequest().url.queryParameter("open"))
            assertEquals("NEEDS_SELECTION", peek.state)
            assertEquals(true, peek.onboarding)
            assertEquals(0, peek.items.size)

            // Кнопка «Подобрать карточки»: open=true создаёт учебную колоду.
            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"state":"READY","items":[{"id":1,"title":"Учебная","description":"",
                           "posterUrl":null,"year":null,"director":null,"actors":[],
                           "durationMinutes":null,"genres":[]}],"nextCursor":null,"onboarding":true}"""
                    )
                    .build()
            )
            val opened = sections.page(
                "films/recommendations/deck", bearer, 10, null, null, open = true,
            )
            val request = server.takeRequest()
            assertEquals("true", request.url.queryParameter("open"))
            assertEquals("READY", opened.state)
            assertEquals(true, opened.onboarding)
            assertEquals(1, opened.items.size)

            // Каталог: onboarding в recommendations, старый бэкенд без поля — false.
            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"packs":[],"recommendations":{"deckState":"NEEDS_SELECTION",
                           "availableCount":0,"onboarding":true},
                           "sections":[{"key":"FOR_YOU","state":"NEEDS_SELECTION","availableCount":0}]}"""
                    )
                    .build()
            )
            val catalog = sections.catalog("films", bearer).body()!!
            server.takeRequest()
            assertEquals(true, catalog.recommendations?.onboarding)
            assertEquals("NEEDS_SELECTION", catalog.recommendations?.deckState)
        }
    }

    @Test
    fun profileParsesTotalDaysWithLegacyFallback() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val profile = retrofit(server).create(ProfileApi::class.java)

            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"id":1,"login":"fan","premium":false,"adsEnabled":false,
                           "passwordProtected":false,"streakDays":2,"totalDays":37}"""
                    )
                    .build()
            )
            val fresh = profile.profile(bearer)
            server.takeRequest()
            assertEquals(37, fresh.totalDays)

            // Старый бэкенд без totalDays — дефолт 0, парсинг не падает.
            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"id":1,"login":"fan","premium":false,"adsEnabled":false,
                           "passwordProtected":false,"streakDays":0}"""
                    )
                    .build()
            )
            val legacy = profile.profile(bearer)
            server.takeRequest()
            assertEquals(0, legacy.totalDays)
        }
    }

    @Test
    fun deckRewardPostsEventIdAndCatalogCarriesRewardAvailable() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val sections = retrofit(server).create(SectionApi::class.java)

            // Исчерпанная free-колода: nextRefreshAt всегда null, предлагается rewarded.
            server.enqueue(
                MockResponse.Builder()
                    .body("""{"state":"EXHAUSTED","items":[],"onboarding":false,"rewardAvailable":true}""")
                    .build()
            )
            val exhausted = sections.page("films/recommendations/deck", bearer, 10, null, null)
            server.takeRequest()
            assertEquals("EXHAUSTED", exhausted.state)
            assertEquals(false, exhausted.onboarding)

            server.enqueue(MockResponse.Builder().code(204).build())
            val eventId = "0f8fad5b-d9cb-469f-a165-70867728950e"
            sections.deckReward("films", bearer, DeckRewardDto(eventId))
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/api/films/recommendations/deck/reward", request.url.encodedPath)
            assertEquals(bearer, request.headers["Authorization"])
            assertEquals("""{"eventId":"$eventId"}""", request.body?.utf8())

            server.enqueue(
                MockResponse.Builder()
                    .body(
                        """{"packs":[],"recommendations":{"deckState":"EXHAUSTED","availableCount":0,
                           "onboarding":false,"rewardAvailable":true},
                           "sections":[{"key":"FOR_YOU","state":"EXHAUSTED","availableCount":0}]}"""
                    )
                    .build()
            )
            val catalog = sections.catalog("films", bearer).body()!!
            server.takeRequest()
            assertEquals(true, catalog.recommendations?.rewardAvailable)

            // Старый бэкенд без rewardAvailable — дефолт false.
            server.enqueue(
                MockResponse.Builder()
                    .body("""{"packs":[],"recommendations":{"deckState":"READY","availableCount":5}}""")
                    .build()
            )
            val legacy = sections.catalog("films", bearer).body()!!
            server.takeRequest()
            assertEquals(false, legacy.recommendations?.rewardAvailable)
        }
    }

    private fun retrofit(server: MockWebServer) =
        NetworkStack(NetworkConfig(server.url("/api/").toString(), allowCleartext = true)).retrofit
}
