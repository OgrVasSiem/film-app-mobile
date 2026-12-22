package com.example.film_app_mobile.data.session

import android.content.Context
import androidx.core.content.edit
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.dataStore.PremiumDataStore
import com.example.film_app_mobile.core.models.SessionMode
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.SessionDto
import com.example.film_app_mobile.core.resources.russianQuantity
import com.example.film_app_mobile.data.error.RequestFailure
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

@Singleton
class AccountSession @Inject constructor(
    @ApplicationContext private val context: Context,
    private val profileApi: ProfileApi,
    @Named("serverNamespace") internal val namespace: String = "",
    private val premiumStore: PremiumDataStore = PremiumDataStore(context),
) {
    internal val jointMatches = com.example.film_app_mobile.core.dataStore.JointMatchStore(context, namespace)
    private val prefs = context.getSharedPreferences("film_session$namespace", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    @Volatile
    private var token: String =
        prefs.getString("encrypted", null)?.let(TokenCipher::decrypt)
            ?: prefs
                .getString("token", null)
                ?.also {
                    check(
                        prefs
                            .edit()
                            .putString("encrypted", TokenCipher.encrypt(it))
                            .remove("token")
                            .commit()
                    )
                }
                .orEmpty()

    private val activeOwner = MutableStateFlow(cachedOwner.takeIf { signedIn && it >= 0 })

    internal val owner = activeOwner.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val premium =
        activeOwner.flatMapLatest { id ->
            if (id == null) flowOf(null) else premiumStore.observe(namespace, id)
        }

    private val profile = MutableStateFlow<ProfileDto?>(null)
    internal val profileChanges = profile.asStateFlow()

    internal suspend fun saveProfile(value: ProfileDto) {
        val changed = profile.value?.premium != value.premium
        premiumStore.save(namespace, value.id, value.premium)
        profile.value = value
        if (changed) catalogChanged()
    }

    internal val catalogs = CatalogStore()

    private val changes = MutableStateFlow(0L)
    internal val catalogChanges = changes.asStateFlow()

    internal fun catalogChanged() {
        changes.value++
    }

    internal val auth
        get() = "Bearer $token"

    private val mode =
        MutableStateFlow(if (token.isEmpty()) SessionMode.Guest else SessionMode.Restoring)
    val session = mode.asStateFlow()

    val onboardingPending: Boolean
        get() = signedIn && prefs.getBoolean("onboarding_pending", false)

    fun markOnboardingPending() {
        prefs.edit { putBoolean("onboarding_pending", true) }
    }

    fun completeOnboarding() {
        prefs.edit { putBoolean("onboarding_pending", false) }
    }

    suspend fun restore() {
        if (mode.value !in listOf(SessionMode.Restoring, SessionMode.Retry)) return
        mode.value = SessionMode.Restoring
        try {
            operation {
                val profile = profileApi.profile(auth)
                saveProfile(profile)
                contentStore.migrate(profile.id)
                check(prefs.edit().putLong("account_id", profile.id).commit())
                activeOwner.value = profile.id
                mode.value = SessionMode.Server
            }
        } catch (_: RequestFailure) {
            if (signedIn) mode.value = SessionMode.Retry
        }
    }

    internal fun requireProtectedProfile() {
        if (profile.value?.passwordProtected != true) {
            throw RequestFailure(R.string.logout_requires_password)
        }
    }

    internal suspend fun <T> operation(block: suspend AccountSession.() -> T): T {
        val expectedToken = token
        return mutex.withLock {
            if (token != expectedToken)
                throw kotlinx.coroutines.CancellationException("Session changed")
            try {
                block()
            } catch (e: HttpException) {
                if (e.code() == 401) endSession()
                if (e.code() == 429) throw rateLimited(e)
                val code = serverErrorCode(e)
                throw RequestFailure(
                    when {
                        code == "INVALID_AVATAR" -> R.string.avatar_invalid
                        e.code() == 413 -> R.string.avatar_too_large
                        e.code() == 404 -> R.string.content_unavailable
                        else -> when (e.code()) {
                            401 -> R.string.invalid_credentials
                            403 -> R.string.premium_required
                            409 -> R.string.login_taken
                            400 -> R.string.invalid_input
                            else -> R.string.server_error
                        }
                    },
                    e,
                    code = code,
                )
            } catch (e: RequestFailure) {
                throw e
            } catch (e: IOException) {
                throw RequestFailure(R.string.connection_error, e)
            }
        }
    }

    private fun serverErrorCode(e: HttpException): String? =
        runCatching {
                val body = e.response()?.errorBody()?.string() ?: return@runCatching null
                kotlinx.serialization.json.Json.parseToJsonElement(body)
                    .jsonObject["code"]
                    ?.jsonPrimitive
                    ?.contentOrNull
            }
            .getOrNull()

    private fun rateLimited(e: HttpException): RequestFailure {
        val seconds = e.response()?.headers()?.get("Retry-After")?.trim()?.toLongOrNull()
        val wait =
            when {
                seconds == null || seconds <= 0 -> null

                seconds < 60 -> {
                    context.russianQuantity(R.plurals.rate_limit_seconds, seconds.toInt())
                }
                else -> {
                    val minutes = ((seconds + 59) / 60).toInt()
                    context.russianQuantity(R.plurals.rate_limit_minutes, minutes)
                }
            }
        return RequestFailure(
            R.string.rate_limited_generic,
            e,
            wait?.let { context.getString(R.string.rate_limited, it) },
        )
    }

    internal val cachedOwner
        get() = prefs.getLong("account_id", -1)

    internal val signedIn
        get() = token.isNotEmpty()

    private val contentStore by lazy { ContentTypeDataStore(context, this) }

    internal suspend fun start(result: SessionDto) {
        catalogs.clear()
        contentStore.migrate(null)
        saveProfile(result.account)
        check(
            prefs
                .edit()
                .putString("encrypted", TokenCipher.encrypt(result.token))
                .putLong("account_id", result.account.id)
                .remove("token")
                .commit()
        )
        activeOwner.value = result.account.id
        token = result.token
        mode.value = SessionMode.Server
    }

    internal suspend fun endSession() {
        val id = cachedOwner
        catalogs.clear()
        activeOwner.value = null
        profile.value = null
        check(prefs.edit().remove("encrypted").remove("token").remove("account_id").commit())
        token = ""
        mode.value = SessionMode.Guest
        if (id >= 0) premiumStore.clear(namespace, id)
    }
}
