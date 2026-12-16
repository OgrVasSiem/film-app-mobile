package com.example.film_app_mobile.core.network.api

import com.example.film_app_mobile.core.network.dto.*
import retrofit2.Response
import retrofit2.http.*

interface JointApi {
    @GET("joint/catalog")
    suspend fun catalog(
        @Header("Authorization") auth: String,
        @Query("contentType") type: String,
    ): JointCatalogDto

    @POST("joint/rooms")
    suspend fun create(
        @Header("Authorization") auth: String,
        @Body body: CreateRoomBody,
    ): JointRoomDto

    @POST("joint/rooms/join")
    suspend fun join(
        @Header("Authorization") auth: String,
        @Body body: JoinRoomBody,
    ): JointRoomDto

    @GET("joint/rooms/{id}/state")
    suspend fun state(
        @Header("Authorization") auth: String,
        @Path("id") id: Long,
        @Header("If-None-Match") tag: String?,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 40,
    ): Response<JointRoomDto>

    @GET("joint/rooms/{id}/matches")
    suspend fun matches(
        @Header("Authorization") auth: String,
        @Path("id") id: Long,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int = 40,
    ): JointMatchesDto

    @PUT("joint/rooms/{id}/cards/{filmId}")
    suspend fun vote(
        @Header("Authorization") auth: String,
        @Path("id") id: Long,
        @Path("filmId") filmId: Long,
        @Body body: JointVoteBody,
    ): JointDecisionDto

    @POST("joint/rooms/{id}/new-round")
    suspend fun next(
        @Header("Authorization") auth: String,
        @Path("id") id: Long,
        @Body body: JointRoundBody,
    ): JointRoomDto

    @POST("joint/reward")
    suspend fun reward(
        @Header("Authorization") auth: String,
        @Body body: JointRewardBody,
    ): JointRewardDto

    @DELETE("joint/rooms/{id}")
    suspend fun close(@Header("Authorization") auth: String, @Path("id") id: Long)
}
