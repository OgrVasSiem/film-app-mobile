package com.example.film_app_mobile.data.repository

import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.data.session.AccountSession
import javax.inject.Inject
import kotlinx.coroutines.flow.map

class ProfileRepository
@Inject
constructor(private val account: AccountSession, private val profileApi: ProfileApi) {
    val premium
        get() = account.premium

    val changes = account.profileChanges.map { it?.ui() }

    suspend fun fresh() = account.operation { save(profileApi.profile(auth)) }

    private suspend fun save(
        dto: com.example.film_app_mobile.core.network.dto.ProfileDto
    ): com.example.film_app_mobile.ui.model.Profile {
        account.saveProfile(dto)
        return dto.ui()
    }

    suspend fun protect(
        login: String,
        password: String,
    ): com.example.film_app_mobile.ui.model.Profile {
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
                } catch (e: retrofit2.HttpException) {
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
            } catch (error: retrofit2.HttpException) {
                if (error.code() == 403 && errorCode(error) == "INVALID_CURRENT_PASSWORD")
                    throw com.example.film_app_mobile.data.error.RequestFailure(
                        com.example.film_app_mobile.R.string.invalid_current,
                        error,
                    )
                throw error
            }
        }

    private fun errorCode(error: retrofit2.HttpException): String? =
        runCatching {
                org.json
                    .JSONObject(error.response()?.errorBody()?.string().orEmpty())
                    .optString("code")
            }
            .getOrNull()

    suspend fun delete() =
        account.operation {
            profileApi.delete(auth, mapOf("confirmed" to true))
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                try {
                    jointMatches.clear(owner.value)
                } finally {
                    endSession()
                }
            }
        }

    suspend fun validatePurchase(
        purchaseId: String,
        productId: String,
        invoiceId: String,
        sandbox: Boolean,
    ) =
        account.operation {
            save(
                profileApi.validatePurchase(
                    auth,
                    com.example.film_app_mobile.core.network.dto.PurchaseValidateDto(
                        purchaseId,
                        productId,
                        invoiceId,
                        sandbox,
                    ),
                )
            )
        }

    suspend fun syncSubscription(
        purchaseId: String,
        productId: String,
        expirationMillis: Long?,
        sandbox: Boolean,
    ) =
        account.operation {
            save(
                profileApi.syncSubscription(
                    auth,
                    com.example.film_app_mobile.core.network.dto.SubscriptionSyncDto(
                        purchaseId,
                        productId,
                        expirationMillis,
                        sandbox,
                    ),
                )
            )
        }
}
