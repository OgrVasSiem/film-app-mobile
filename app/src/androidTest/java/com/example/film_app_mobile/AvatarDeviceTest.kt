package com.example.film_app_mobile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.viewModelScope
import androidx.test.platform.app.InstrumentationRegistry
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.example.film_app_mobile.core.models.AvatarCrop
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.SessionDto
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.image.*
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.avatar.AvatarViewModel
import java.io.File
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AvatarDeviceTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val server = MockWebServer()
    private lateinit var stack: NetworkStack
    private lateinit var session: AccountSession
    private lateinit var profile: ProfileRepository
    private val user = ProfileDto(80, "test", false, true, false, 0, avatarId = "dino-1",
        avatarUrl = "/api/avatars/dino-1")

    @Before
    fun setup() {
        server.start()
        stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
        val api = stack.retrofit.create(ProfileApi::class.java)
        session = AccountSession(app, api, UUID.randomUUID().toString())
        profile = ProfileRepository(session, api)
        runBlocking { session.start(SessionDto("fixture", user)) }
    }

    @After
    fun cleanup() {
        runBlocking { session.endSession() }
        server.close()
    }

    @Test
    fun exifPickerCancellationAndCompression() = runBlocking {
        val file = File.createTempFile("avatar", ".jpg", app.cacheDir)
        try {
            val pixels = IntArray(800 * 600) { Random.nextInt() or 0xff000000.toInt() }
            val source = Bitmap.createBitmap(pixels, 800, 600, Bitmap.Config.ARGB_8888)
            file.outputStream().use { source.compress(Bitmap.CompressFormat.JPEG, 100, it) }
            ExifInterface(file).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
            val photo = readPhoto(app.contentResolver, Uri.fromFile(file))
            assertEquals(600, photo.width)
            assertEquals(800, photo.height)
            val crop = AvatarCrop().adjust(600, 800, 1.5f, 10f, -10f)
            assertEquals(0, crop.frame(600, 800).left)
            assertEquals(800, crop.frame(600, 800).bottom)
            val bytes = encodeAvatar(photo, crop)
            assertTrue(bytes.size in 1..65536)
            val result = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            assertEquals(320, result.width)
            assertEquals(320, result.height)
            server.enqueue(MockResponse.Builder().body("[]").build())
            val vm = AvatarViewModel(profile, app)
            try {
                withTimeout(5000) { vm.viewState.first { it.choices != null && !it.request.busy } }
                withContext(Dispatchers.Main) {
                    vm.pick(null)
                    vm.pick(Uri.fromFile(file))
                }
                withTimeout(5000) { vm.viewState.first { it.photo != null && !it.request.busy } }
                withContext(Dispatchers.Main) { vm.cancel() }
                assertEquals(1, server.requestCount)
                assertNull(vm.viewState.value.photo)
                assertEquals(user.avatarId, vm.viewState.value.current)
            } finally {
                vm.viewModelScope.cancel()
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun invalidAndLargePhotoRetainProfileAndUseRawJpeg() = runBlocking {
        val image = byteArrayOf(1, 2, 3, 4)
        for ((code, expected) in listOf(400 to R.string.avatar_invalid, 413 to R.string.avatar_too_large)) {
            val error = if (code == 400) "INVALID_AVATAR" else "AVATAR_TOO_LARGE"
            server.enqueue(MockResponse.Builder().code(code).body("""{"code":"$error"}""").build())
            val failure = runCatching { profile.uploadAvatar(image) }.exceptionOrNull()
            assertEquals(expected, (failure as RequestFailure).messageId)
            val sent = server.takeRequest()
            assertEquals("PUT", sent.method)
            assertEquals("/api/me/avatar", sent.url.encodedPath)
            assertEquals("image/jpeg", sent.headers["Content-Type"])
            assertEquals(image.size.toLong(), sent.bodySize)
            assertEquals(user, session.profileChanges.value)
        }
        val updated = user.copy(avatarId = "dino-2", avatarUrl = "/api/avatars/dino-2")
        server.enqueue(MockResponse.Builder().body(stack.json.encodeToString(updated)).build())
        profile.selectAvatar("dino-2")
        val sent = server.takeRequest()
        assertEquals("application/json", sent.headers["Content-Type"]?.substringBefore(';'))
        assertEquals(updated, session.profileChanges.value)
    }

    @Test
    fun privatePhotosNeverUseSharedCoilCacheOrForeignHosts() = runBlocking {
        val avatars = AvatarLoader(app, stack, session)
        val url = requireNotNull(avatars.resolve("/api/avatars/one"))
        assertEquals(server.url("/api/avatars/one").toString(), url)
        assertNull(avatars.resolve("/api/pack-covers/example"))
        assertNull(avatars.resolve("https://example.org/api/avatars/one"))
        assertNull(avatars.resolve("//localhost:8080/api/avatars/one"))
        assertNull(avatars.loader.diskCache)
        assertNull(avatars.loader.memoryCache)
        val body = encodeAvatar(Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888), AvatarCrop())
        server.enqueue(MockResponse.Builder().addHeader("Content-Type", "image/jpeg")
            .body(okio.Buffer().write(body)).build())
        val request = ImageRequest.Builder(app).data(url).size(80, 80).build()
        assertTrue(avatars.loader.execute(request) is SuccessResult)
        assertEquals("Bearer fixture", server.takeRequest().headers["Authorization"])
        session.endSession()
        session.start(SessionDto("other", user.copy(id = 84)))
        server.enqueue(MockResponse.Builder().code(404).build())
        assertFalse(avatars.loader.execute(request) is SuccessResult)
        assertEquals("Bearer other", server.takeRequest().headers["Authorization"])
        avatars.loader.shutdown()
    }
}
