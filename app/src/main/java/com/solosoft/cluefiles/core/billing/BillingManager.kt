package com.solosoft.cluefiles.core.billing

import android.app.Activity
import android.content.Context
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.ProductType
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.getCustomerInfoWith
import com.revenuecat.purchases.getProductsWith
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.revenuecat.purchases.models.StoreProduct
import com.revenuecat.purchases.purchaseWith
import com.revenuecat.purchases.restorePurchasesWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Catalogue of one-time products. Reusable shape for future Solo Soft logic games. */
object Products {
    const val ALL_ACCESS = "cluefiles_all_access"
    const val PACK_EXPRESS = "cluefiles_pack_express"
    const val PACK_HARBOR = "cluefiles_pack_harbor"
    const val PACK_MASQUERADE = "cluefiles_pack_masquerade"
    const val PACK_LODGE = "cluefiles_pack_lodge"
    const val HINTS_25 = "cluefiles_hints_25"

    const val ENT_ALL_ACCESS = "all_access"

    val ALL = listOf(ALL_ACCESS, PACK_EXPRESS, PACK_HARBOR, PACK_MASQUERADE, PACK_LODGE, HINTS_25)

    /** Fallback prices shown before Play Billing returns localized prices. */
    val FALLBACK_PRICES = mapOf(
        ALL_ACCESS to "$7.99", PACK_EXPRESS to "$2.99", PACK_HARBOR to "$2.99",
        PACK_MASQUERADE to "$2.99", PACK_LODGE to "$2.99", HINTS_25 to "$1.99",
    )

    const val HINTS_PER_PACK = 25
}

data class BillingState(
    val available: Boolean = false,
    val entitlements: Set<String> = emptySet(),
    val prices: Map<String, String> = Products.FALLBACK_PRICES,
) {
    val allAccess: Boolean get() = Products.ENT_ALL_ACCESS in entitlements
    fun owns(entitlement: String?): Boolean = entitlement == null || allAccess || entitlement in entitlements
    fun price(productId: String) = prices[productId] ?: Products.FALLBACK_PRICES[productId] ?: ""
}

sealed class PurchaseOutcome {
    data object Success : PurchaseOutcome()
    data object Cancelled : PurchaseOutcome()
    data object Unavailable : PurchaseOutcome()
    data class Failed(val message: String) : PurchaseOutcome()
}

/**
 * RevenueCat wrapper. With a blank API key it runs in a safe preview mode: nothing is
 * configured, purchases report [PurchaseOutcome.Unavailable] and cached entitlements are kept.
 */
class BillingManager(
    context: Context,
    private val apiKey: String,
    private val debug: Boolean,
    cachedEntitlements: Set<String>,
    private val onEntitlementsChanged: (Set<String>) -> Unit,
) {
    private val appContext = context.applicationContext
    private val products = HashMap<String, StoreProduct>()
    private val _state = MutableStateFlow(BillingState(entitlements = cachedEntitlements))
    val state: StateFlow<BillingState> = _state.asStateFlow()

    val isConfigured: Boolean get() = apiKey.isNotBlank() && runCatching { Purchases.isConfigured }.getOrDefault(false)

    fun start() {
        if (apiKey.isBlank()) return
        runCatching {
            Purchases.logLevel = if (debug) LogLevel.DEBUG else LogLevel.WARN
            if (!Purchases.isConfigured) {
                Purchases.configure(
                    PurchasesConfiguration.Builder(appContext, apiKey)
                        .automaticDeviceIdentifierCollectionEnabled(false)
                        .build(),
                )
            }
            Purchases.sharedInstance.updatedCustomerInfoListener = UpdatedCustomerInfoListener { apply(it) }
            _state.value = _state.value.copy(available = true)
            refresh()
            loadProducts()
        }
    }

    fun refresh() {
        if (!isConfigured) return
        Purchases.sharedInstance.getCustomerInfoWith(onError = { }, onSuccess = { apply(it) })
    }

    private fun loadProducts() {
        Purchases.sharedInstance.getProductsWith(
            productIds = Products.ALL,
            type = ProductType.INAPP,
            onError = { },
            onGetStoreProducts = { list ->
                val prices = HashMap(_state.value.prices)
                list.forEach { p ->
                    val id = p.id.substringBefore(':')
                    products[id] = p
                    prices[id] = p.price.formatted
                }
                _state.value = _state.value.copy(prices = prices)
            },
        )
    }

    fun purchase(activity: Activity, productId: String, onResult: (PurchaseOutcome, String?) -> Unit) {
        if (!isConfigured) { onResult(PurchaseOutcome.Unavailable, null); return }
        val cached = products[productId]
        if (cached != null) {
            launchPurchase(activity, cached, onResult)
            return
        }
        Purchases.sharedInstance.getProductsWith(
            productIds = listOf(productId),
            type = ProductType.INAPP,
            onError = { onResult(PurchaseOutcome.Unavailable, null) },
            onGetStoreProducts = { list ->
                val fetched = list.firstOrNull { it.id.substringBefore(':') == productId }
                if (fetched == null) {
                    onResult(PurchaseOutcome.Unavailable, null)
                } else {
                    products[productId] = fetched
                    _state.value = _state.value.copy(prices = _state.value.prices + (productId to fetched.price.formatted))
                    launchPurchase(activity, fetched, onResult)
                }
            },
        )
    }

    private fun launchPurchase(activity: Activity, product: StoreProduct, onResult: (PurchaseOutcome, String?) -> Unit) {
        Purchases.sharedInstance.purchaseWith(
            PurchaseParams.Builder(activity, product).build(),
            onError = { error, cancelled ->
                onResult(if (cancelled) PurchaseOutcome.Cancelled else PurchaseOutcome.Failed(error.message), null)
            },
            onSuccess = { txn, info ->
                apply(info)
                onResult(PurchaseOutcome.Success, txn?.orderId ?: txn?.purchaseToken)
            },
        )
    }

    fun restore(onResult: (PurchaseOutcome, Boolean) -> Unit) {
        if (!isConfigured) { onResult(PurchaseOutcome.Unavailable, false); return }
        Purchases.sharedInstance.restorePurchasesWith(
            onError = { onResult(PurchaseOutcome.Failed(it.message), false) },
            onSuccess = { info ->
                apply(info)
                onResult(PurchaseOutcome.Success, info.entitlements.active.isNotEmpty())
            },
        )
    }

    private fun apply(info: CustomerInfo) {
        val active = info.entitlements.active.keys.toSet()
        _state.value = _state.value.copy(entitlements = active)
        onEntitlementsChanged(active)
    }
}
