package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.model.BillingCycle
import com.example.model.SubscriptionTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlayProductOfferUi(
  val formattedPrice: String,
  val offerToken: String
)

data class PlayBillingUiState(
  val isPlayStoreConnected: Boolean = false,
  val isLoading: Boolean = false,
  val hasPendingPurchase: Boolean = false,
  val activePlayTier: SubscriptionTier? = null,
  val statusMessage: String? = null,
  val proMonthlyOffer: PlayProductOfferUi? = null,
  val proAnnualOffer: PlayProductOfferUi? = null,
  val ultraMonthlyOffer: PlayProductOfferUi? = null,
  val ultraAnnualOffer: PlayProductOfferUi? = null
)

class PlayBillingManager(
  context: Context,
  private val onEntitledTierChanged: (SubscriptionTier) -> Unit,
  private val onBillingNotice: (String) -> Unit
) : PurchasesUpdatedListener {

  companion object {
    const val PRODUCT_PRO_ID = "tanmay_vpn_pro"
    const val PRODUCT_ULTRA_ID = "tanmay_vpn_ultra"
    const val BASE_PLAN_MONTHLY = "monthly"
    const val BASE_PLAN_ANNUAL = "annual"
  }

  private val appContext = context.applicationContext
  private val _uiState = MutableStateFlow(PlayBillingUiState())
  val uiState: StateFlow<PlayBillingUiState> = _uiState.asStateFlow()

  @Volatile
  private var productDetailsMap: Map<String, ProductDetails> = emptyMap()

  @Volatile
  private var activePurchaseToken: String? = null

  @Volatile
  private var hasConfirmedPlayEntitlement: Boolean = false

  private val billingClient: BillingClient? = runCatching {
    BillingClient.newBuilder(appContext)
      .setListener(this)
      .enablePendingPurchases(
        PendingPurchasesParams.newBuilder()
          .enableOneTimeProducts()
          .enablePrepaidPlans()
          .build()
      )
      .enableAutoServiceReconnection()
      .build()
  }.getOrNull()

  fun startConnection() {
    val client = billingClient ?: run {
      _uiState.update {
        it.copy(
          isPlayStoreConnected = false,
          isLoading = false,
          statusMessage = "Google Play Billing unavailable on this device."
        )
      }
      return
    }
    try {
      if (client.isReady) {
        querySubscriptionsAndPurchases()
        return
      }
      _uiState.update { it.copy(isLoading = true) }
      client.startConnection(object : BillingClientStateListener {
        override fun onBillingSetupFinished(billingResult: BillingResult) {
          if (billingResult.responseCode == BillingResponseCode.OK) {
            _uiState.update {
              it.copy(
                isPlayStoreConnected = true,
                isLoading = false,
                statusMessage = null
              )
            }
            querySubscriptionsAndPurchases()
          } else {
            _uiState.update {
              it.copy(
                isPlayStoreConnected = false,
                isLoading = false,
                statusMessage = "Google Play Billing unavailable (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }})"
              )
            }
          }
        }

        override fun onBillingServiceDisconnected() {
          _uiState.update { it.copy(isPlayStoreConnected = false, isLoading = false) }
        }
      })
    } catch (e: Exception) {
      _uiState.update {
        it.copy(
          isPlayStoreConnected = false,
          isLoading = false,
          statusMessage = "Google Play connection error: ${e.localizedMessage ?: "Unavailable"}"
        )
      }
    }
  }

  fun refreshPurchases() {
    val client = billingClient
    if (client == null || !runCatching { client.isReady }.getOrDefault(false)) {
      startConnection()
      return
    }
    querySubscriptionsAndPurchases()
  }

  private fun querySubscriptionsAndPurchases() {
    queryProductDetails()
    queryActivePurchases()
  }

  private fun queryProductDetails() {
    val client = billingClient ?: return
    val productList = listOf(
      QueryProductDetailsParams.Product.newBuilder()
        .setProductId(PRODUCT_PRO_ID)
        .setProductType(ProductType.SUBS)
        .build(),
      QueryProductDetailsParams.Product.newBuilder()
        .setProductId(PRODUCT_ULTRA_ID)
        .setProductType(ProductType.SUBS)
        .build()
    )
    val params = QueryProductDetailsParams.newBuilder()
      .setProductList(productList)
      .build()

    runCatching {
      client.queryProductDetailsAsync(params) { billingResult, queryResult ->
        if (billingResult.responseCode == BillingResponseCode.OK) {
          val list = queryResult.productDetailsList
          val mapped = list.associateBy { it.productId }
          productDetailsMap = mapped

          val proDetails = mapped[PRODUCT_PRO_ID]
          val ultraDetails = mapped[PRODUCT_ULTRA_ID]

          val proMonthly = extractOffer(proDetails, BASE_PLAN_MONTHLY)
          val proAnnual = extractOffer(proDetails, BASE_PLAN_ANNUAL)
          val ultraMonthly = extractOffer(ultraDetails, BASE_PLAN_MONTHLY)
          val ultraAnnual = extractOffer(ultraDetails, BASE_PLAN_ANNUAL)

          val message = if (list.isEmpty()) {
            "Google Play connected. Register subscription IDs '$PRODUCT_PRO_ID' and '$PRODUCT_ULTRA_ID' in Google Play Console to enable live checkout."
          } else {
            null
          }

          _uiState.update {
            it.copy(
              proMonthlyOffer = proMonthly,
              proAnnualOffer = proAnnual,
              ultraMonthlyOffer = ultraMonthly,
              ultraAnnualOffer = ultraAnnual,
              statusMessage = message
            )
          }
        } else {
          _uiState.update {
            it.copy(
              statusMessage = "Unable to load Google Play plans (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }})"
            )
          }
        }
      }
    }
  }

  private fun extractOffer(
    details: ProductDetails?,
    preferredBasePlanId: String
  ): PlayProductOfferUi? {
    val offers = details?.subscriptionOfferDetails ?: return null
    val matchingOffer = offers.firstOrNull {
      it.basePlanId.equals(preferredBasePlanId, ignoreCase = true)
    } ?: offers.firstOrNull() ?: return null

    val price = matchingOffer.pricingPhases.pricingPhaseList.firstOrNull()?.formattedPrice
      ?: return null
    return PlayProductOfferUi(
      formattedPrice = price,
      offerToken = matchingOffer.offerToken
    )
  }

  fun queryActivePurchases() {
    val client = billingClient ?: return
    val params = QueryPurchasesParams.newBuilder()
      .setProductType(ProductType.SUBS)
      .build()

    runCatching {
      client.queryPurchasesAsync(params) { billingResult, purchases ->
        if (billingResult.responseCode == BillingResponseCode.OK) {
          processPurchases(purchases, isFromRestoreOrInit = true)
        }
      }
    }
  }

  override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
    when (billingResult.responseCode) {
      BillingResponseCode.OK -> {
        if (!purchases.isNullOrEmpty()) {
          processPurchases(purchases, isFromRestoreOrInit = false)
        }
      }
      BillingResponseCode.USER_CANCELED -> {
        onBillingNotice("Google Play purchase canceled.")
      }
      BillingResponseCode.ITEM_ALREADY_OWNED -> {
        queryActivePurchases()
        onBillingNotice("Subscription already owned in Google Play. Restoring access.")
      }
      else -> {
        onBillingNotice(
          "Google Play checkout error: ${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }}"
        )
      }
    }
  }

  private fun processPurchases(purchases: List<Purchase>, isFromRestoreOrInit: Boolean) {
    var highestTier: SubscriptionTier? = null
    var hasPending = false
    var newestToken: String? = null

    for (purchase in purchases) {
      when (purchase.purchaseState) {
        Purchase.PurchaseState.PURCHASED -> {
          if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
              .setPurchaseToken(purchase.purchaseToken)
              .build()
            runCatching {
              billingClient?.acknowledgePurchase(ackParams) { ackResult ->
                if (ackResult.responseCode == BillingResponseCode.OK && !isFromRestoreOrInit) {
                  onBillingNotice("Google Play subscription activated!")
                }
              }
            }
          }
          if (purchase.products.contains(PRODUCT_ULTRA_ID)) {
            highestTier = SubscriptionTier.ULTRA
            newestToken = purchase.purchaseToken
          } else if (purchase.products.contains(PRODUCT_PRO_ID) && highestTier != SubscriptionTier.ULTRA) {
            highestTier = SubscriptionTier.PRO
            newestToken = purchase.purchaseToken
          }
        }
        Purchase.PurchaseState.PENDING -> {
          hasPending = true
          onBillingNotice("Purchase is pending Google Play payment confirmation.")
        }
        else -> Unit
      }
    }

    activePurchaseToken = newestToken
    _uiState.update {
      it.copy(
        activePlayTier = highestTier,
        hasPendingPurchase = hasPending
      )
    }

    if (highestTier != null) {
      hasConfirmedPlayEntitlement = true
      onEntitledTierChanged(highestTier)
    } else if (hasConfirmedPlayEntitlement) {
      hasConfirmedPlayEntitlement = false
      onEntitledTierChanged(SubscriptionTier.FREE)
    }
  }

  fun launchSubscriptionPurchase(
    activity: Activity,
    tier: SubscriptionTier,
    billingCycle: BillingCycle
  ) {
    if (tier == SubscriptionTier.FREE) {
      onBillingNotice("Free Shield is always active when no paid Google Play subscription is active.")
      return
    }

    val client = billingClient
    if (client == null || !runCatching { client.isReady }.getOrDefault(false)) {
      startConnection()
      onBillingNotice("Connecting to Google Play Store... Please try again in a moment.")
      return
    }

    val productId = when (tier) {
      SubscriptionTier.PRO -> PRODUCT_PRO_ID
      SubscriptionTier.ULTRA -> PRODUCT_ULTRA_ID
      SubscriptionTier.FREE -> return
    }

    val productDetails = productDetailsMap[productId]
    val offer = when (tier) {
      SubscriptionTier.PRO -> if (billingCycle == BillingCycle.ANNUAL) {
        _uiState.value.proAnnualOffer ?: _uiState.value.proMonthlyOffer
      } else {
        _uiState.value.proMonthlyOffer ?: _uiState.value.proAnnualOffer
      }
      SubscriptionTier.ULTRA -> if (billingCycle == BillingCycle.ANNUAL) {
        _uiState.value.ultraAnnualOffer ?: _uiState.value.ultraMonthlyOffer
      } else {
        _uiState.value.ultraMonthlyOffer ?: _uiState.value.ultraAnnualOffer
      }
      SubscriptionTier.FREE -> null
    }

    if (productDetails == null || offer == null) {
      onBillingNotice(
        "Google Play product '$productId' not found yet. Publish this app & create '$productId' in Google Play Console to buy via Google Play."
      )
      return
    }

    try {
      val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
        .setProductDetails(productDetails)
        .setOfferToken(offer.offerToken)
        .build()

      val flowBuilder = BillingFlowParams.newBuilder()
        .setProductDetailsParamsList(listOf(productParams))

      val existingToken = activePurchaseToken
      if (!existingToken.isNullOrBlank()) {
        flowBuilder.setSubscriptionUpdateParams(
          BillingFlowParams.SubscriptionUpdateParams.newBuilder()
            .setOldPurchaseToken(existingToken)
            .setSubscriptionReplacementMode(
              BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.WITH_TIME_PRORATION
            )
            .build()
        )
      }

      val launchResult = client.launchBillingFlow(activity, flowBuilder.build())
      if (launchResult.responseCode != BillingResponseCode.OK) {
        onBillingNotice(
          "Could not open Google Play checkout (${launchResult.debugMessage.ifBlank { "code ${launchResult.responseCode}" }})"
        )
      }
    } catch (e: Exception) {
      onBillingNotice("Unable to open Google Play checkout: ${e.localizedMessage ?: "Try again"}")
    }
  }

  fun endConnection() {
    runCatching { billingClient?.endConnection() }
  }
}
