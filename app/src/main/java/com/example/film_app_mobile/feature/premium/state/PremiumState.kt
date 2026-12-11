package com.example.film_app_mobile.feature.premium.state

import com.example.film_app_mobile.R
import com.example.film_app_mobile.presentation.RequestStatus

enum class PremiumTerm(val months: Int, val label: Int) {
    MONTH(1, R.string.term_month),
    QUARTER(3, R.string.term_quarter),
    YEAR(12, R.string.term_year),
}

data class PremiumState(
    val term: PremiumTerm,
    val pending: PendingPurchase? = null,
    val prices: Map<PremiumTerm, String> = emptyMap(),
    val pricesLoading: Boolean = false,
    val request: RequestStatus = RequestStatus.Idle,
    val loginChangeRequired: Boolean = false,
    val protectLogin: String? = null,
    val notice: Int? = null,
    val active: Boolean = false,
    val purchased: Boolean = false,
)

/** A completed RuStore purchase whose server validation has not succeeded yet. */
data class PendingPurchase(
    val purchaseId: String,
    val productId: String,
    val invoiceId: String,
    val sandbox: Boolean,
) : java.io.Serializable
