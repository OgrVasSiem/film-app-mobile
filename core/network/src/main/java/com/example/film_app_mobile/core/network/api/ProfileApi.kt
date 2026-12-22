package com.example.film_app_mobile.core.network.api

import com.example.film_app_mobile.core.network.dto.*
import okhttp3.RequestBody
import retrofit2.http.*

interface ProfileApi {
    @GET("avatars")
    suspend fun avatars(@Header("Authorization") auth: String): List<AvatarDto>

    @PUT("me/avatar")
    suspend fun selectAvatar(
        @Header("Authorization") auth: String,
        @Body selection: Map<String, String>,
    ): ProfileDto

    @PUT("me/avatar")
    suspend fun uploadAvatar(
        @Header("Authorization") auth: String,
        @Body image: RequestBody,
    ): ProfileDto

    @GET("me") suspend fun profile(@Header("Authorization") auth: String): ProfileDto

    @PUT("me/password")
    suspend fun protect(
        @Header("Authorization") auth: String,
        @Body body: Map<String, String>,
    ): ProfileDto

    @PUT("me/password/change")
    suspend fun changePassword(
        @Header("Authorization") auth: String,
        @Body body: Map<String, String>,
    )

    @PUT("me/login")
    suspend fun rename(
        @Header("Authorization") auth: String,
        @Body body: Map<String, String>,
    ): ProfileDto

    @GET("me/login-availability")
    suspend fun availability(
        @Header("Authorization") auth: String,
        @Query("login") login: String,
    ): LoginAvailability

    @HTTP(method = "DELETE", path = "me", hasBody = true)
    suspend fun delete(@Header("Authorization") auth: String, @Body body: Map<String, Boolean>)

    @POST("premium/validate")
    suspend fun validatePurchase(
        @Header("Authorization") auth: String,
        @Body body: PurchaseValidateDto,
    ): ProfileDto

    @POST("premium/sync")
    suspend fun syncSubscription(
        @Header("Authorization") auth: String,
        @Body body: SubscriptionSyncDto,
    ): ProfileDto
}
