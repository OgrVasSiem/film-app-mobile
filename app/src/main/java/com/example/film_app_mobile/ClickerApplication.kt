package com.example.film_app_mobile

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.example.film_app_mobile.core.network.NetworkStack
import com.yandex.mobile.ads.common.YandexAds
import dagger.hilt.android.HiltAndroidApp
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltAndroidApp
class ClickerApplication : Application(), SingletonImageLoader.Factory {
    @Inject lateinit var networkStack: NetworkStack

    private val initialization = CompletableDeferred<Unit>()
    internal val adsReady: Deferred<Unit>
        get() = initialization

    // Загрузка картинок идёт через общий сетевой стек (с DoH-фолбэком DNS).
    // Для картинок включаем ретраи и редиректы: API-клиент их запрещает,
    // из-за чего постеры терялись при кратковременных сбоях сети.
    private val imageClient by lazy {
        networkStack.client.newBuilder()
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { imageClient }))
            }
            .build()

    override fun onCreate() {
        super.onCreate()
        YandexAds.initialize(this) { initialization.complete(Unit) }
        CoroutineScope(Dispatchers.IO).launch {
            databaseList().filter { legacyDatabaseName.matches(it) }.forEach { deleteDatabase(it) }
            File(filesDir, "covers").deleteRecursively()
            File(cacheDir, "posters").deleteRecursively()
            File(noBackupFilesDir, "posters").deleteRecursively()
            cacheDir
                .listFiles()
                ?.filter {
                    legacyDatabaseName.matches(it.name.removeSuffix(".lck")) &&
                        it.name.endsWith(".lck")
                }
                ?.forEach { it.delete() }
            for (suffix in listOf("", "-wal", "-shm", "-journal")) {
                File(noBackupFilesDir, "androidx.work.workdb" + suffix).delete()
                File(getDatabasePath("androidx.work.workdb").path + suffix).delete()
            }
        }
    }

    private companion object {
        val legacyDatabaseName = Regex("films(?:-[a-f0-9]{64})?\\.db")
    }
}
