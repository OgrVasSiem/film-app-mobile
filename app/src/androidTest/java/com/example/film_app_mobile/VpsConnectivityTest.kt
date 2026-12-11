package com.example.film_app_mobile

import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class VpsConnectivityTest {
    @Test(timeout = 45_000L)
    fun serverRespondsToAnonymousProfileRequest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveApi") == "true")
        val client = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true)).client
        val request = Request.Builder().url(BuildConfig.API_BASE_URL + "me").build()
        client.newCall(request).execute().use { assertEquals(401, it.code) }
    }
}
