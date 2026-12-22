package com.example.film_app_mobile.core.network.api

import com.example.film_app_mobile.core.network.dto.*
import retrofit2.http.*

interface SectionApi {
    @GET("{type}/catalog")
    suspend fun catalog(
        @Path("type") type: String,
        @Header("Authorization") auth: String,
        @Header("If-None-Match") etag: String? = null,
    ): retrofit2.Response<CatalogDto>

    @PUT("{type}/packs/{id}/like")
    suspend fun like(
        @Path("type") type: String,
        @Path("id") id: Long,
        @Header("Authorization") auth: String,
    )

    @DELETE("{type}/packs/{id}/like")
    suspend fun unlike(
        @Path("type") type: String,
        @Path("id") id: Long,
        @Header("Authorization") auth: String,
    )

    @GET
    suspend fun page(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
        @Query("status") status: String?,
        @Query("genre") genre: String? = null,
        @Query("sort") sort: String? = null,
        @Query("includeDecided") includeDecided: Boolean? = null,
        @Query("open") open: Boolean? = null,
    ): FilmPageDto

    @GET
    suspend fun pick(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Query("mood") mood: String? = null,
    ): FilmPick

    @POST("{type}/recommendations/deck/reward")
    suspend fun deckReward(
        @Path("type") type: String,
        @Header("Authorization") auth: String,
        @Body body: DeckRewardDto,
    ): retrofit2.Response<Unit>

    @GET suspend fun overview(@Url url: String, @Header("Authorization") auth: String): Overview

    @DELETE("{type}/library/joint-matches")
    suspend fun clearJointMatches(
        @Path("type") type: String,
        @Header("Authorization") auth: String,
    ): retrofit2.Response<Unit>

    @GET suspend fun card(@Url url: String, @Header("Authorization") auth: String): FilmDto

    @PUT
    suspend fun decide(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Body decision: DecisionDto,
    )

    @PUT
    suspend fun rate(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Body body: RatingBody,
    )

    @DELETE suspend fun reset(@Url url: String, @Header("Authorization") auth: String)
}
