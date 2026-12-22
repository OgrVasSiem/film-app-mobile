package com.example.film_app_mobile

import com.example.film_app_mobile.core.dataStore.shouldAskForRating
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingPromptTest {
    @Test
    fun laterCanRepeatOnlyOnAnotherEligibleLaunch() {
        assertFalse(shouldAskForRating(1, null, false))
        assertTrue(shouldAskForRating(2, null, false))
        assertFalse(shouldAskForRating(2, 2, false))
        assertTrue(shouldAskForRating(3, 2, false))
        assertFalse(shouldAskForRating(3, 2, true))
        assertFalse(shouldAskForRating(4, 3, false))
    }
}
