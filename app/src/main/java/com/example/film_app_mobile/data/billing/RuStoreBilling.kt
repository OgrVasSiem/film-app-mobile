package com.example.film_app_mobile.data.billing

import android.content.Context
import android.content.Intent
import com.example.film_app_mobile.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import ru.rustore.sdk.core.tasks.OnFailureListener
import ru.rustore.sdk.core.tasks.OnSuccessListener
import ru.rustore.sdk.core.tasks.Task
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.model.PreferredPurchaseType
import ru.rustore.sdk.pay.model.ProductId
import ru.rustore.sdk.pay.model.ProductPurchaseParams
import ru.rustore.sdk.pay.model.ProductType
import ru.rustore.sdk.pay.model.RuStorePaymentException
import ru.rustore.sdk.pay.model.SdkTheme
import ru.rustore.sdk.pay.model.SubscriptionPurchase
import ru.rustore.sdk.pay.model.SubscriptionPurchaseStatus

sealed interface PurchaseOutcome {
    data class Success(val purchaseId: String, val invoiceId: String, val sandbox: Boolean) :
        PurchaseOutcome

    data object Cancelled : PurchaseOutcome

    data class Failed(val cause: Throwable) : PurchaseOutcome

    data object Unavailable : PurchaseOutcome
}

data class ActiveSubscription(
    val purchaseId: String,
    val productId: String,
    val expirationMillis: Long?,
    val sandbox: Boolean,
)

/**
 * Thin wrapper over RuStore Pay SDK. Stays inert while RUSTORE_CONSOLE_APP_ID in gradle.properties
 * is blank, so the rest of the app keeps working and shows the "payment unavailable" notice instead
 * of touching the SDK. Since 2026-12-09 the console app ID is provisioned and billing is active.
 */
@Singleton
open class RuStoreBilling @Inject constructor(@ApplicationContext private val context: Context) {
    open val configured: Boolean
        get() = BuildConfig.RUSTORE_CONSOLE_APP_ID.isNotBlank()

    fun handleIntent(intent: Intent?) {
        if (!configured || intent == null) return
        runCatching {
            RuStorePayClient.instance.getIntentInteractor().proceedIntent(intent, SdkTheme.LIGHT)
        }
    }

    open suspend fun prices(productIds: List<String>): Map<String, String> {
        if (!configured || productIds.isEmpty()) return emptyMap()
        return RuStorePayClient.instance.getProductInteractor()
            .getProducts(productIds.map(::ProductId))
            .awaitSuspending()
            .filter { it.type == ProductType.SUBSCRIPTION && it.amountLabel.value.isNotBlank() }
            .associate { it.productId.value to it.amountLabel.value }
    }

    open suspend fun purchase(productId: String): PurchaseOutcome {
        if (!configured || productId.isBlank()) return PurchaseOutcome.Unavailable
        return try {
            val params = ProductPurchaseParams(productId = ProductId(productId))
            val result =
                RuStorePayClient.instance
                    .getPurchaseInteractor()
                    .purchase(
                        params = params,
                        preferredPurchaseType = PreferredPurchaseType.ONE_STEP,
                        sdkTheme = SdkTheme.LIGHT,
                        purchaseEventListener = null,
                    )
                    .awaitSuspending()
            PurchaseOutcome.Success(result.purchaseId.value, result.invoiceId.value, result.sandbox)
        } catch (cancelled: RuStorePaymentException.ProductPurchaseCancelled) {
            PurchaseOutcome.Cancelled
        } catch (failure: Throwable) {
            PurchaseOutcome.Failed(failure)
        }
    }

    open suspend fun activeSubscription(): ActiveSubscription? {
        if (!configured) return null
        return try {
            RuStorePayClient.instance
                .getPurchaseInteractor()
                .getPurchases(ProductType.SUBSCRIPTION, SubscriptionPurchaseStatus.ACTIVE, null)
                .awaitSuspending()
                .filterIsInstance<SubscriptionPurchase>()
                .firstOrNull()
                ?.let {
                    ActiveSubscription(
                        it.purchaseId.value,
                        it.productId.value,
                        it.expirationDate?.time,
                        it.sandbox,
                    )
                }
        } catch (failure: Throwable) {
            null
        }
    }
}

private suspend fun <T> Task<T>.awaitSuspending(): T =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener(
            object : OnSuccessListener<T> {
                override fun onSuccess(value: T) {
                    continuation.resume(value)
                }
            }
        )
        addOnFailureListener(
            object : OnFailureListener {
                override fun onFailure(throwable: Throwable) {
                    continuation.resumeWithException(throwable)
                }
            }
        )
    }
