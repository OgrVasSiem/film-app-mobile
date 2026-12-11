package com.example.film_app_mobile.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class PurchaseValidateDto(
    val purchaseId: String,
    val productId: String,
    val invoiceId: String,
    val sandbox: Boolean,
)

@Serializable
data class SubscriptionSyncDto(
    val purchaseId: String,
    val productId: String,
    val expirationMillis: Long?,
    val sandbox: Boolean,
)
