package com.ferrea.data.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.*
import com.ferrea.app.AppFeatures
import com.ferrea.app.DevFlags
import com.ferrea.app.di.IoDispatcher
import com.ferrea.data.local.datastore.AppStateStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class TipOption(val id: String, val price: String)

@Singleton
class BillingManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val appStateStore: AppStateStore
) : PurchasesUpdatedListener {

    private val coroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _isSupporter = MutableStateFlow(AppFeatures.TIPS_ENABLED && DevFlags.FORCE_SUPPORTER)
    val isSupporter: StateFlow<Boolean> = _isSupporter.asStateFlow()

    private val _ownedTipIds = MutableStateFlow(DevFlags.FORCE_OWNED_TIPS)
    val ownedTipIds: StateFlow<Set<String>> = _ownedTipIds.asStateFlow()

    private val _availableTips = MutableStateFlow<List<TipOption>>(emptyList())
    val availableTips: StateFlow<List<TipOption>> = _availableTips.asStateFlow()

    private var productDetailsById: Map<String, ProductDetails> = emptyMap()

    private val _tipsUnavailable = MutableStateFlow(false)
    val tipsUnavailable: StateFlow<Boolean> = _tipsUnavailable.asStateFlow()

    private val tipProductIds = listOf("tip_warmup", "tip_working", "tip_top")

    // Built on first use, so with tips off no Play Billing client is ever created.
    private val billingClient by lazy {
        BillingClient.newBuilder(context)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
    }

    init {
        coroutineScope.launch {
            // Tips are off: never connect to Play Billing and never show a supporter badge.
            if (!AppFeatures.TIPS_ENABLED) {
                _tipsUnavailable.value = true
                return@launch
            }
            // The saved flag covers launches where Play cannot be reached.
            _isSupporter.value = DevFlags.FORCE_SUPPORTER || appStateStore.state.first()?.isSupporter == true
            if (DevFlags.FORCE_TIPS_UNAVAILABLE) {
                _tipsUnavailable.value = true
            } else if (DevFlags.FORCE_PREVIEW_TIPS) {
                _availableTips.value = listOf(
                    TipOption("tip_warmup", "€1.99"),
                    TipOption("tip_working", "€4.99"),
                    TipOption("tip_top", "€9.99")
                )
            } else {
                startConnection()
            }
        }
    }

    private suspend fun saveSupporterStatus(isSupporter: Boolean) {
        _isSupporter.value = isSupporter || DevFlags.FORCE_SUPPORTER
        appStateStore.updateState { it.copy(isSupporter = isSupporter) }
    }

    private fun startConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    coroutineScope.launch {
                        queryPurchases()
                        queryProductDetails()
                    }
                } else {
                    _tipsUnavailable.value = true
                }
            }

            override fun onBillingServiceDisconnected() {
                // Try to restart the connection on the next request to
                // Google Play by calling the startConnection() method.
                _tipsUnavailable.value = _availableTips.value.isEmpty()
            }
        })
    }

    private suspend fun queryProductDetails() {
        val productList = tipProductIds.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val productDetailsResult = billingClient.queryProductDetails(params)
        if (productDetailsResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            val detailsList = productDetailsResult.productDetailsList ?: emptyList()
            // Sort by price roughly or preserve ID order
            val sortedList = detailsList.sortedBy {
                tipProductIds.indexOf(it.productId)
            }
            productDetailsById = sortedList.associateBy { it.productId }
            _availableTips.value = sortedList.map { details ->
                TipOption(
                    id = details.productId,
                    price = details.oneTimePurchaseOfferDetails?.formattedPrice.orEmpty()
                )
            }
            _tipsUnavailable.value = sortedList.isEmpty()
        } else {
            _tipsUnavailable.value = true
        }
    }

    private suspend fun queryPurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        val purchasesResult = billingClient.queryPurchasesAsync(params)
        if (purchasesResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            val purchases = purchasesResult.purchasesList
            val ownedTips = purchases
                .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                .flatMap { it.products }
                .filter { it in tipProductIds }
                .toSet()
            _ownedTipIds.value = ownedTips + DevFlags.FORCE_OWNED_TIPS
            saveSupporterStatus(ownedTips.isNotEmpty())

            // Acknowledge unacknowledged purchases
            for (purchase in purchases) {
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged) {
                    acknowledgePurchase(purchase.purchaseToken)
                }
            }
        }
    }

    fun launchBillingFlow(activity: Activity, tipId: String) {
        val productDetails = productDetailsById[tipId] ?: return
        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .build()
        )

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        billingClient.launchBillingFlow(activity, billingFlowParams)
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            // Handle an error caused by a user cancelling the purchase flow.
            Log.d("BillingManager", "User canceled purchase")
        } else {
            // Handle any other error codes.
            Log.e("BillingManager", "Billing error: ${billingResult.responseCode}")
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            coroutineScope.launch {
                val boughtTips = purchase.products.filter { it in tipProductIds }
                if (boughtTips.isNotEmpty()) {
                    _ownedTipIds.value = _ownedTipIds.value + boughtTips
                    saveSupporterStatus(true)
                }
                if (!purchase.isAcknowledged) {
                    acknowledgePurchase(purchase.purchaseToken)
                }
            }
        }
    }

    private suspend fun acknowledgePurchase(purchaseToken: String) {
        val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()
        billingClient.acknowledgePurchase(acknowledgePurchaseParams)
    }
}
