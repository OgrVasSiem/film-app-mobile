package com.example.film_app_mobile.data.image

import android.content.Context
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.data.session.AccountSession
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.HttpUrl

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface AvatarEntryPoint {
    fun avatars(): AvatarLoader
}

@Singleton
internal class AvatarLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stack: NetworkStack,
    private val session: AccountSession,
) {
    private val server = stack.retrofit.baseUrl()

    val client by lazy {
        stack.client.newBuilder()
            .addInterceptor { chain ->
                val request = chain.request()
                if (!session.signedIn || !allowed(request.url)) throw IOException("Invalid avatar request")
                val authenticated = request.newBuilder()
                    .header("Authorization", session.auth)
                    .build()
                chain.proceed(authenticated)
            }
            .build()
    }

    // Private photos live only in the composable currently displaying them.
    val loader by lazy {
        ImageLoader.Builder(context)
            .memoryCache(null)
            .diskCache(null)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
            .build()
    }

    fun resolve(path: String?): String? =
        path?.let { server.resolve(it) }?.takeIf(::allowed)?.toString()

    private fun allowed(url: HttpUrl): Boolean =
        url.scheme == server.scheme && url.host == server.host && url.port == server.port &&
            url.username.isEmpty() && url.password.isEmpty() &&
            url.encodedPath.startsWith(server.encodedPath + "avatars/") &&
            url.pathSegments.size == server.pathSegments.size + 1 &&
            url.pathSegments.last().isNotBlank()
}
