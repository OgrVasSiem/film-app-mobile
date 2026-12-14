package com.example.film_app_mobile

import com.example.film_app_mobile.data.session.supportsAppTraffic
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InternetConnectionTest {
    @Test
    fun acceptsInternetVpnEvenWhenValidationIsUnavailable() {
        assertTrue(supportsAppTraffic(internet = true, validated = false, vpn = true))
        assertTrue(supportsAppTraffic(internet = true, validated = true, vpn = false))
        assertFalse(supportsAppTraffic(internet = true, validated = false, vpn = false))
        assertFalse(supportsAppTraffic(internet = false, validated = false, vpn = true))
    }
}
