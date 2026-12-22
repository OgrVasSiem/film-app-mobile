package com.example.film_app_mobile.data.repository

import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.Avatar
import com.example.film_app_mobile.core.models.Profile
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.PurchaseValidateDto
import com.example.film_app_mobile.core.network.dto.SubscriptionSyncDto
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.image.MAX_AVATAR_BYTES
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.data.session.AccountSession
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

class ProfileRepository
@Inject
constructor(private val account: AccountSession, private val profileApi: ProfileApi) {
    val premium
        get() = account.premium

    val changes = account.profileChanges.map { it?.ui() }

    suspend fun fresh() = account.operation { save(profileApi.profile(auth)) }

    private suspend fun save(
        dto: ProfileDto
    ): Profile {
        account.saveProfile(dto)
        return dto.ui()
    }

    suspend fun avatars() = account.operation {
        profileApi.avatars(auth).map { Avatar(it.avatarId, it.avatarUrl) }
    }

    suspend fun selectAvatar(id: String) = account.operation {
        save(profileApi.selectAvatar(auth, mapOf("avatarId" to id)))
    }

    suspend fun uploadAvatar(jpeg: ByteArray) = account.operation {
        if (jpeg.size > MAX_AVATAR_BYTES) throw RequestFailure(R.string.avatar_too_large)
        val body = jpeg.toRequestBody("image/jpeg".toMediaType())
        save(profileApi.uploadAvatar(auth, body))
    }

    suspend fun protect(
        login: String,
        password: String,
    ): Profile {
        val profile = account.profileChanges.value?.ui() ?: fresh()
        if (profile.passwordProtected) return profile
        if (profile.loginChangeRequired && profile.login == login)
            throw com.example.film_app_mobile.data.error.RequestFailure(
                com.example.film_app_mobile.R.string.choose_login_first
            )
        if (profile.login != login) rename(login)
        return protect(password)
    }

    suspend fun protect(password: String) =
        account.operation {
            val dto =
                try {
                    profileApi.protect(auth, mapOf("password" to password))
                } catch (e: HttpException) {
                    if (e.code() != 409) throw e
                    when (errorCode(e)) {
                        "ALREADY_PROTECTED" -> profileApi.profile(auth)
                        "LOGIN_CHANGE_REQUIRED" -> {
                            save(profileApi.profile(auth))
                            throw com.example.film_app_mobile.data.error.RequestFailure(
                                com.example.film_app_mobile.R.string.choose_login_first,
                                e,
                            )
                        }

                        else -> throw e
                    }
                }
            save(dto)
        }

    suspend fun rename(login: String) =
        account.operation { save(profileApi.rename(auth, mapOf("login" to login))) }

    suspend fun available(login: String) =
        account.operation { profileApi.availability(auth, login).available }

    suspend fun changePassword(current: String, password: String) =
        account.operation {
            try {
                profileApi.changePassword(
                    auth,
                    mapOf("currentPassword" to current, "newPassword" to password),
                )
            } catch (error: HttpException) {
                if (error.code() == 403 && errorCode(error) == "INVALID_CURRENT_PASSWORD")
                    throw com.example.film_app_mobile.data.error.RequestFailure(
                        com.example.film_app_mobile.R.string.invalid_current,
                        error,
                    )
                throw error
            }
        }

    private fun errorCode(error: HttpException): String? =
        runCatching {
            org.json
                .JSONObject(error.response()?.errorBody()?.string().orEmpty())
                .optString("code")
        }
            .getOrNull()

    suspend fun delete() {
        account.operation {
            profileApi.delete(auth, mapOf("confirmed" to true))

            withContext(NonCancellable) {
                try {
                    jointMatches.clear(owner.value)
                } finally {
                    endSession()
                }
            }
        }
    }

    suspend fun validatePurchase(
        purchaseId: String,
        productId: String,
        invoiceId: String,
        sandbox: Boolean,
    ) = account.operation {
        save(
            dto = profileApi.validatePurchase(
                auth = auth,
                body = PurchaseValidateDto(
                    purchaseId = purchaseId,
                    productId = productId,
                    invoiceId = invoiceId,
                    sandbox = sandbox,
                ),
            )
        )
    }

    suspend fun syncSubscription(
        purchaseId: String,
        productId: String,
        expirationMillis: Long?,
        sandbox: Boolean,
    ) = account.operation {
            save(
                profileApi.syncSubscription(
                    auth,
                    SubscriptionSyncDto(
                        purchaseId = purchaseId,
                        productId = productId,
                        expirationMillis = expirationMillis,
                        sandbox = sandbox,
                    ),
                )
            )
        }

}
