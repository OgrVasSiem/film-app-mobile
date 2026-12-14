package com.example.film_app_mobile.core.network.api

import com.example.film_app_mobile.core.network.dto.*
import retrofit2.http.*

interface SectionApi {
    @GET("{type}/catalog")
    suspend fun catalog(
        @Path("type") type: String,
        @Header("Authorization") auth: String,
    ): CatalogDto

    @GET
    suspend fun page(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
        @Query("status") status: String?,
        @Query("genre") genre: String? = null,
        @Query("sort") sort: String? = null,
    ): FilmPageDto

    @GET
    suspend fun pick(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Query("mood") mood: String? = null,
    ): FilmPick

    @GET suspend fun overview(@Url url: String, @Header("Authorization") auth: String): Overview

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
