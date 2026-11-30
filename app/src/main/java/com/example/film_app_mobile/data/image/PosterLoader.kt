package com.example.film_app_mobile.data.image

import com.example.film_app_mobile.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrl

internal fun resolveImageUrl(url: String?): String? {
    if (url.isNullOrBlank()) return null

    val server = BuildConfig.API_BASE_URL.toHttpUrl()
    val address = server.resolve(url) ?: return null

    val sameServer = address.scheme == server.scheme &&
            address.host == server.host &&
            address.port == server.port

    val localDebug = BuildConfig.DEBUG &&
            address.scheme == "http" &&
            sameServer

    if (!address.isHttps && !localDebug) return null

    return address.toString()
}