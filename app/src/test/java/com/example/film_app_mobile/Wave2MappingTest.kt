package com.example.film_app_mobile

import com.example.film_app_mobile.core.models.Mood
import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.core.network.dto.UserRatingDto
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.feature.onboarding.OnboardingViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Wave2MappingTest {
    private fun dto(
        userRating: UserRatingDto? = null,
        viewerRating: Int? = null,
    ) =
        FilmDto(
            id = 1,
            title = "Film",
            description = "",
            posterUrl = null,
            year = null,
            director = null,
            actors = emptyList(),
            durationMinutes = null,
            genres = emptyList(),
            userRating = userRating,
            viewerRating = viewerRating,
        )

    @Test
    fun mapperCarriesUserAndViewerRatings() {
        val film = dto(userRating = UserRatingDto(4.5, 12), viewerRating = 5).ui()
        assertEquals(4.5, film.userRating ?: 0.0, 0.0001)
        assertEquals(12L, film.userVotes)
        assertEquals(5, film.viewerRating)
    }

    @Test
    fun mapperDegradesOnLegacyBackend() {
        val film = dto().ui()
        assertNull(film.userRating)
        assertNull(film.userVotes)
        assertNull(film.viewerRating)
    }

    @Test
    fun moodQueryIsNullOnlyForAny() {
        assertNull(Mood.ANY.query)
        assertEquals("GRIPPING", Mood.GRIPPING.query)
        assertEquals("EPIC", Mood.EPIC.query)
    }

    @Test
    fun moodFromUnknownOrDefaultsToAny() {
        assertEquals(Mood.ANY, Mood.from(null))
        assertEquals(Mood.ANY, Mood.from("SOMETHING_NEW"))
        assertEquals(Mood.COZY, Mood.from("COZY"))
    }

    @Test
    fun onboardingExpectsLaterSwipeAsFourthStep() {
        assertEquals(
            listOf("WILL_WATCH", "WONT_WATCH", "WATCHED", "LATER"),
            OnboardingViewModel.EXPECTED,
        )
    }
}
