package com.example.firebase

import android.content.Context
import com.example.R
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsResolverOption
import com.example.model.NetworkSecurityAudit
import com.example.model.SpeedBenchmarkResult
import com.example.model.SubscriptionTier
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseSyncRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(expectedUid: String? = null): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    if (expectedUid != null) {
      check(uid == expectedUid) { "Signed-in user changed; refusing cross-user write." }
    }
    return uid
  }

  private fun userDocRef(userId: String) = db.collection("users").document(userId)

  private fun configDocRef(userId: String) =
    userDocRef(userId).collection("config").document(CONFIG_DOC_ID)

  private fun auditsCollectionRef(userId: String) =
    userDocRef(userId).collection("securityAudits")

  private fun speedTestsCollectionRef(userId: String) =
    userDocRef(userId).collection("speedTests")

  fun observeUserProfile(userId: String): Flow<CloudUserProfile?> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid"
    emitAll(
      userDocRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logFlowError(error, OperationType.GET, path, uid)
          throw error
        }
    )
  }

  fun observeVpnConfig(userId: String): Flow<CloudVpnConfig?> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/config/$CONFIG_DOC_ID"
    emitAll(
      configDocRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(CloudVpnConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logFlowError(error, OperationType.GET, path, uid)
          throw error
        }
    )
  }

  fun observeSecurityAudits(userId: String): Flow<List<CloudSecurityAudit>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/securityAudits"
    emitAll(
      auditsCollectionRef(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(15)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            CloudSecurityAudit::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeSpeedBenchmarks(userId: String): Flow<List<CloudSpeedBenchmark>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/speedTests"
    emitAll(
      speedTestsCollectionRef(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(15)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            CloudSpeedBenchmark::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun ensureUserWorkspace(
    userId: String,
    displayName: String,
    email: String?,
    localSettings: VpnSettingsState
  ): Result<Unit> {
    var activePath = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      val profileRef = userDocRef(uid)
      val profileSnapshot = profileRef.get().await()
      if (!profileSnapshot.exists()) {
        val profile = CloudUserProfile(
          userId = uid,
          displayName = displayName.ifBlank { "Tanmay VPN User" },
          email = email,
          subscriptionTier = localSettings.subscriptionTier.id,
          billingCycle = localSettings.billingCycle.id,
          designTheme = localSettings.designTheme.id
        )
        profileRef.set(profile.toCreateMap()).await()
      }

      val configRef = configDocRef(uid)
      activePath = configRef.path
      val configSnapshot = configRef.get().await()
      if (!configSnapshot.exists()) {
        val config = CloudVpnConfig.fromSettings(uid, localSettings)
        configRef.set(config.toCreateMap()).await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, activePath)
      Result.failure(e)
    }
  }

  suspend fun updateProfilePreferences(
    userId: String,
    designTheme: AppDesignTheme,
    subscriptionTier: SubscriptionTier,
    billingCycle: BillingCycle
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      userDocRef(uid).update(
        mapOf(
          "designTheme" to designTheme.id,
          "subscriptionTier" to subscriptionTier.id,
          "billingCycle" to billingCycle.id,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun syncVpnConfig(userId: String, settings: VpnSettingsState): Result<Unit> {
    val path = "users/$userId/config/$CONFIG_DOC_ID"
    return try {
      val uid = requireUserId(userId)
      val configRef = configDocRef(uid)
      val snapshot = configRef.get().await()
      if (!snapshot.exists()) {
        configRef.set(CloudVpnConfig.fromSettings(uid, settings).toCreateMap()).await()
      } else {
        configRef.update(
          mapOf(
            "selectedServerId" to settings.selectedServerId.ifBlank { "in-mum-01" }.take(64),
            "protocol" to settings.protocol.name,
            "dnsResolver" to settings.dnsResolver.id,
            "malwareShieldEnabled" to settings.malwareShieldEnabled,
            "adTrackerBlockerEnabled" to settings.adTrackerBlockerEnabled,
            "phishingGuardEnabled" to settings.phishingGuardEnabled,
            "cryptoMinerGuardEnabled" to settings.cryptoMinerGuardEnabled,
            "socialTrackerBlockerEnabled" to settings.socialTrackerBlockerEnabled,
            "familySafeFilterEnabled" to settings.familySafeFilterEnabled,
            "dohEncryptedDnsEnabled" to settings.dohEncryptedDnsEnabled,
            "killSwitchEnabled" to settings.killSwitchEnabled,
            "dnsLeakProtectionEnabled" to settings.dnsLeakProtectionEnabled,
            "ipv6LeakGuardEnabled" to settings.ipv6LeakGuardEnabled,
            "autoConnectOnLaunch" to settings.autoConnectOnLaunch,
            "mtuSize" to settings.mtuSize.coerceIn(576, 1500),
            "favoriteServerIds" to settings.favoriteServerIds.take(50).map { it.take(200) },
            "bypassedPackages" to settings.bypassedPackages.take(200).map { it.take(200) },
            "customBlockedDomains" to settings.customBlockedDomains.take(200).map { it.take(200) },
            "customAllowedDomains" to settings.customAllowedDomains.take(200).map { it.take(200) },
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateServerAndDns(
    userId: String,
    selectedServerId: String,
    dnsResolver: DnsResolverOption
  ): Result<Unit> {
    val path = "users/$userId/config/$CONFIG_DOC_ID"
    return try {
      val uid = requireUserId(userId)
      configDocRef(uid).update(
        mapOf(
          "selectedServerId" to selectedServerId.ifBlank { "in-mum-01" }.take(64),
          "dnsResolver" to dnsResolver.id,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateProtocolAndTunnel(
    userId: String,
    protocol: VpnProtocol,
    mtuSize: Int,
    autoConnectOnLaunch: Boolean
  ): Result<Unit> {
    val path = "users/$userId/config/$CONFIG_DOC_ID"
    return try {
      val uid = requireUserId(userId)
      configDocRef(uid).update(
        mapOf(
          "protocol" to protocol.name,
          "mtuSize" to mtuSize.coerceIn(576, 1500),
          "autoConnectOnLaunch" to autoConnectOnLaunch,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveSecurityAudit(userId: String, audit: NetworkSecurityAudit): Result<Unit> {
    var path = "users/$userId/securityAudits"
    return try {
      val uid = requireUserId(userId)
      val docRef = auditsCollectionRef(uid).document()
      path = docRef.path
      val payload = CloudSecurityAudit.fromNetworkAudit(uid, audit).toCreateMap()
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteSecurityAudit(userId: String, auditId: String): Result<Unit> {
    val path = "users/$userId/securityAudits/$auditId"
    return try {
      val uid = requireUserId(userId)
      require(auditId.isNotBlank()) { "Audit ID must not be blank" }
      auditsCollectionRef(uid).document(auditId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveSpeedBenchmark(
    userId: String,
    result: SpeedBenchmarkResult,
    serverLabel: String,
    protocol: VpnProtocol
  ): Result<Unit> {
    var path = "users/$userId/speedTests"
    return try {
      val uid = requireUserId(userId)
      val docRef = speedTestsCollectionRef(uid).document()
      path = docRef.path
      val payload = CloudSpeedBenchmark.fromResult(uid, result, serverLabel, protocol).toCreateMap()
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteSpeedBenchmark(userId: String, testId: String): Result<Unit> {
    val path = "users/$userId/speedTests/$testId"
    return try {
      val uid = requireUserId(userId)
      require(testId.isNotBlank()) { "Speed test ID must not be blank" }
      speedTestsCollectionRef(uid).document(testId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private fun logFlowError(
    error: Throwable,
    operationType: OperationType,
    path: String,
    uid: String
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
  }

  companion object {
    const val CONFIG_DOC_ID = "vpn_settings"
  }
}
