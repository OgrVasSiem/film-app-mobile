package com.example.film_app_mobile.core.network

import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.core.network.dto.*
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test

class ServiceContractsTest {
    @Test
    fun servicesUseOneApiPrefixAndSharedFilmSchema() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val retrofit =
                NetworkStack(NetworkConfig(server.url("/api/").toString(), allowCleartext = true))
                    .retrofit
            val auth = retrofit.create(AuthApi::class.java)
            val profile = retrofit.create(ProfileApi::class.java)
            val sections = retrofit.create(SectionApi::class.java)
            val account =
                """{"id":1,"login":"filmfan","premium":true,"adsEnabled":false,"passwordProtected":false,"streakDays":2}"""
            val session = """{"token":"test","account":$account}"""
            val films =
                """[{"id":2,"title":"Film","description":"","posterUrl":null,"year":null,"director":null,"actors":[],"durationMinutes":null,"genres":[]}]"""
            val credentials = CredentialsDto("filmfan", "password")
            val bearer = "Bearer test"

            fun respond(body: String, code: Int = 200) {
                server.enqueue(MockResponse.Builder().code(code).body(body).build())
            }
            fun verify(method: String, path: String, authenticated: Boolean = true) {
                val request = server.takeRequest()
                if (path == "auth/start") assertEquals(0L, request.bodySize)
                assertEquals(method, request.method)
                assertEquals(
                    "/api/$path",
                    request.url.encodedPath + (request.url.encodedQuery?.let { "?$it" } ?: ""),
                )
                assertEquals(if (authenticated) bearer else null, request.headers["Authorization"])
            }

            server.enqueue(MockResponse.Builder().code(503).addHeader("Retry-After", "0").build())
            respond(session, 201)
            val failure = runCatching { auth.start() }.exceptionOrNull() as? retrofit2.HttpException
            assertEquals(503, failure?.code())
            verify("POST", "auth/start", false)
            assertEquals(true, auth.start().account.premium)
            verify("POST", "auth/start", false)
            respond(session)
            assertEquals("test", auth.login(credentials).token)
            verify("POST", "auth/login", false)
            respond(account)
            assertEquals(false, profile.profile(bearer).adsEnabled)
            verify("GET", "me")
            respond(
                """{"packs":[{"id":3,"title":"Pack","description":"","premium":true,"locked":false}],"covers":{}}"""
            )
            assertEquals(false, sections.catalog("films", bearer).body()!!.packs.single().locked)
            verify("GET", "films/catalog")
            respond("""{"items":$films,"nextCursor":null}""")
            val film =
                sections.page("films/packs/3/films/page", bearer, 10, "a+/=", null).items.single()
            verify("GET", "films/packs/3/films/page?limit=10&cursor=a%2B%2F%3D")
            respond(
                """{"film":null,"source":"PERSONALIZED","completedToday":true,"nextRefreshAt":"2026-12-03T00:00:00+03:00"}"""
            )
            val pick = sections.pick("films/recommendations/film", bearer)
            assertEquals(true, pick.completedToday)
            assertEquals("2026-12-03T00:00:00+03:00", pick.nextRefreshAt)
            verify("GET", "films/recommendations/film")
            server.enqueue(MockResponse.Builder().code(204).build())
            sections.decide("films/library/${film.id}", bearer, DecisionDto("WATCHED"))
            verify("PUT", "films/library/2")
            respond("""{"items":$films,"nextCursor":null}""")
            assertEquals(
                film,
                sections.page("films/library/page", bearer, 10, null, "WATCHED").items.single(),
            )
            verify("GET", "films/library/page?limit=10&status=WATCHED")
            for (type in listOf("films", "series")) {
                for (key in listOf("DAY", "HOLIDAY", "MONTH")) {
                    respond("""{"items":[],"nextCursor":null}""")
                    sections.page("$type/decks/$key", bearer, 1, null, null)
                    verify("GET", "$type/decks/$key?limit=1")
                }
            }
            server.enqueue(MockResponse.Builder().code(204).build())
            sections.reset("films/library/${film.id}", bearer)
            verify("DELETE", "films/library/2")
            server.enqueue(MockResponse.Builder().code(204).build())
            auth.logout(bearer)
            verify("POST", "auth/logout")
        }
    }
}
