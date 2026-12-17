package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsResolverOption
import com.example.model.SubscriptionTier
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import java.io.IOException
import java.util.WeakHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private object VpnDataStoreHolder {
  private val lock = Any()
  private val stores = WeakHashMap<Context, DataStore<Preferences>>()

  fun get(context: Context): DataStore<Preferences> {
    val appContext = context.applicationContext ?: context
    synchronized(lock) {
      return stores.getOrPut(appContext) {
        PreferenceDataStoreFactory.create(
          corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() }
          ),
          produceFile = { appContext.preferencesDataStoreFile("tanmay_vpn_prefs") }
        )
      }
    }
  }
}

private val Context.vpnDataStore: DataStore<Preferences>
  get() = VpnDataStoreHolder.get(this)

class VpnPreferencesRepository(private val context: Context) {

  private object Keys {
    val SELECTED_SERVER_ID = stringPreferencesKey("selected_server_id")
    val PROTOCOL = stringPreferencesKey("protocol")
    val DNS_RESOLVER = stringPreferencesKey("dns_resolver")
    val MALWARE_SHIELD = booleanPreferencesKey("malware_shield")
    val AD_TRACKER_BLOCKER = booleanPreferencesKey("ad_tracker_blocker")
    val PHISHING_GUARD = booleanPreferencesKey("phishing_guard")
    val CRYPTO_MINER_GUARD = booleanPreferencesKey("crypto_miner_guard")
    val SOCIAL_TRACKER_BLOCKER = booleanPreferencesKey("social_tracker_blocker")
    val FAMILY_SAFE_FILTER = booleanPreferencesKey("family_safe_filter")
    val DOH_ENCRYPTED_DNS = booleanPreferencesKey("doh_encrypted_dns")
    val KILL_SWITCH = booleanPreferencesKey("kill_switch")
    val DNS_LEAK_PROTECTION = booleanPreferencesKey("dns_leak_protection")
    val IPV6_LEAK_GUARD = booleanPreferencesKey("ipv6_leak_guard")
    val AUTO_CONNECT = booleanPreferencesKey("auto_connect")
    val MTU_SIZE = intPreferencesKey("mtu_size")
    val FAVORITE_SERVERS = stringSetPreferencesKey("favorite_servers")
    val BYPASSED_PACKAGES = stringSetPreferencesKey("bypassed_packages")
    val CUSTOM_BLOCKED_DOMAINS = stringSetPreferencesKey("custom_blocked_domains")
    val CUSTOM_ALLOWED_DOMAINS = stringSetPreferencesKey("custom_allowed_domains")
    val DESIGN_THEME = stringPreferencesKey("design_theme")
    val SUBSCRIPTION_TIER = stringPreferencesKey("subscription_tier")
    val BILLING_CYCLE = stringPreferencesKey("billing_cycle")
  }

  val settingsFlow: Flow<VpnSettingsState> = context.vpnDataStore.data
    .catch { exception ->
      if (exception is IOException) {
        Log.w(TAG, "Error reading VPN preferences; falling back to defaults", exception)
        emit(emptyPreferences())
      } else {
        throw exception
      }
    }
    .map { prefs ->
      VpnSettingsState(
        selectedServerId = prefs[Keys.SELECTED_SERVER_ID] ?: "in-mum-01",
        protocol = prefs[Keys.PROTOCOL]?.let { name ->
          VpnProtocol.entries.firstOrNull { it.name == name }
        } ?: VpnProtocol.DNS_SHIELD,
        dnsResolver = prefs[Keys.DNS_RESOLVER]?.let { id ->
          DnsResolverOption.entries.firstOrNull { it.id == id }
        } ?: DnsResolverOption.QUAD9,
        malwareShieldEnabled = prefs[Keys.MALWARE_SHIELD] ?: true,
        adTrackerBlockerEnabled = prefs[Keys.AD_TRACKER_BLOCKER] ?: true,
        phishingGuardEnabled = prefs[Keys.PHISHING_GUARD] ?: true,
        cryptoMinerGuardEnabled = prefs[Keys.CRYPTO_MINER_GUARD] ?: true,
        socialTrackerBlockerEnabled = prefs[Keys.SOCIAL_TRACKER_BLOCKER] ?: false,
        familySafeFilterEnabled = prefs[Keys.FAMILY_SAFE_FILTER] ?: false,
        dohEncryptedDnsEnabled = prefs[Keys.DOH_ENCRYPTED_DNS] ?: true,
        killSwitchEnabled = prefs[Keys.KILL_SWITCH] ?: false,
        dnsLeakProtectionEnabled = prefs[Keys.DNS_LEAK_PROTECTION] ?: true,
        ipv6LeakGuardEnabled = prefs[Keys.IPV6_LEAK_GUARD] ?: true,
        autoConnectOnLaunch = prefs[Keys.AUTO_CONNECT] ?: false,
        mtuSize = (prefs[Keys.MTU_SIZE] ?: 1400).coerceIn(576, 1500),
        favoriteServerIds = prefs[Keys.FAVORITE_SERVERS]
          ?: setOf("in-mum-01", "us-sjc-01", "nl-ams-01"),
        bypassedPackages = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet(),
        customBlockedDomains = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet(),
        customAllowedDomains = prefs[Keys.CUSTOM_ALLOWED_DOMAINS] ?: emptySet(),
        designTheme = prefs[Keys.DESIGN_THEME]?.let { id ->
          AppDesignTheme.entries.firstOrNull { it.id == id }
        } ?: AppDesignTheme.PREMIUM_NEON,
        subscriptionTier = prefs[Keys.SUBSCRIPTION_TIER]?.let { id ->
          SubscriptionTier.entries.firstOrNull { it.id == id }
        } ?: SubscriptionTier.FREE,
        billingCycle = prefs[Keys.BILLING_CYCLE]?.let { id ->
          BillingCycle.entries.firstOrNull { it.id == id }
        } ?: BillingCycle.MONTHLY
      )
    }

  private suspend inline fun safeEdit(crossinline transform: (MutablePreferences) -> Unit) {
    try {
      context.vpnDataStore.edit { prefs -> transform(prefs) }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Failed to persist VPN preference", e)
    }
  }

  suspend fun setSelectedServer(serverId: String) {
    safeEdit { it[Keys.SELECTED_SERVER_ID] = serverId }
  }

  suspend fun setProtocol(protocol: VpnProtocol) {
    safeEdit { it[Keys.PROTOCOL] = protocol.name }
  }

  suspend fun setDnsResolver(resolver: DnsResolverOption) {
    safeEdit { it[Keys.DNS_RESOLVER] = resolver.id }
  }

  suspend fun setMalwareShield(enabled: Boolean) {
    safeEdit { it[Keys.MALWARE_SHIELD] = enabled }
  }

  suspend fun setAdTrackerBlocker(enabled: Boolean) {
    safeEdit { it[Keys.AD_TRACKER_BLOCKER] = enabled }
  }

  suspend fun setPhishingGuard(enabled: Boolean) {
    safeEdit { it[Keys.PHISHING_GUARD] = enabled }
  }

  suspend fun setCryptoMinerGuard(enabled: Boolean) {
    safeEdit { it[Keys.CRYPTO_MINER_GUARD] = enabled }
  }

  suspend fun setSocialTrackerBlocker(enabled: Boolean) {
    safeEdit { it[Keys.SOCIAL_TRACKER_BLOCKER] = enabled }
  }

  suspend fun setFamilySafeFilter(enabled: Boolean) {
    safeEdit { it[Keys.FAMILY_SAFE_FILTER] = enabled }
  }

  suspend fun setDohEncryptedDns(enabled: Boolean) {
    safeEdit { it[Keys.DOH_ENCRYPTED_DNS] = enabled }
  }

  suspend fun setKillSwitch(enabled: Boolean) {
    safeEdit { it[Keys.KILL_SWITCH] = enabled }
  }

  suspend fun setDnsLeakProtection(enabled: Boolean) {
    safeEdit { it[Keys.DNS_LEAK_PROTECTION] = enabled }
  }

  suspend fun setIpv6LeakGuard(enabled: Boolean) {
    safeEdit { it[Keys.IPV6_LEAK_GUARD] = enabled }
  }

  suspend fun setAutoConnect(enabled: Boolean) {
    safeEdit { it[Keys.AUTO_CONNECT] = enabled }
  }

  suspend fun setMtuSize(mtu: Int) {
    safeEdit { it[Keys.MTU_SIZE] = mtu.coerceIn(576, 1500) }
  }

  suspend fun toggleFavoriteServer(serverId: String) {
    safeEdit { prefs ->
      val current = prefs[Keys.FAVORITE_SERVERS] ?: setOf("in-mum-01", "us-sjc-01", "nl-ams-01")
      prefs[Keys.FAVORITE_SERVERS] =
        if (current.contains(serverId)) current - serverId else current + serverId
    }
  }

  suspend fun toggleBypassedPackage(packageName: String) {
    safeEdit { prefs ->
      val current = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet()
      prefs[Keys.BYPASSED_PACKAGES] =
        if (current.contains(packageName)) current - packageName else current + packageName
    }
  }

  suspend fun addCustomBlockedDomain(domain: String) {
    val clean = cleanHostname(domain) ?: return
    safeEdit { prefs ->
      val blocked = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      val allowed = prefs[Keys.CUSTOM_ALLOWED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = blocked + clean
      prefs[Keys.CUSTOM_ALLOWED_DOMAINS] = allowed - clean
    }
  }

  suspend fun removeCustomBlockedDomain(domain: String) {
    safeEdit { prefs ->
      val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current - domain
    }
  }

  suspend fun addCustomAllowedDomain(domain: String) {
    val clean = cleanHostname(domain) ?: return
    safeEdit { prefs ->
      val allowed = prefs[Keys.CUSTOM_ALLOWED_DOMAINS] ?: emptySet()
      val blocked = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_ALLOWED_DOMAINS] = allowed + clean
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = blocked - clean
    }
  }

  suspend fun removeCustomAllowedDomain(domain: String) {
    safeEdit { prefs ->
      val current = prefs[Keys.CUSTOM_ALLOWED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_ALLOWED_DOMAINS] = current - domain
    }
  }

  private fun cleanHostname(raw: String): String? {
    val clean = raw.trim().lowercase().removePrefix("https://").removePrefix("http://")
      .substringBefore("/").substringBefore(":").trimEnd('.')
    return if (clean.isBlank() || !clean.contains(".")) null else clean
  }

  suspend fun setDesignTheme(theme: AppDesignTheme) {
    safeEdit { it[Keys.DESIGN_THEME] = theme.id }
  }

  suspend fun setSubscriptionTier(tier: SubscriptionTier) {
    safeEdit { prefs ->
      prefs[Keys.SUBSCRIPTION_TIER] = tier.id
      if (tier == SubscriptionTier.FREE) {
        val currentProto = prefs[Keys.PROTOCOL]?.let { n -> VpnProtocol.entries.firstOrNull { it.name == n } }
        if (currentProto != null && !tier.includes(currentProto.requiredTier)) {
          prefs[Keys.PROTOCOL] = VpnProtocol.DNS_SHIELD.name
        }
        val currentServerId = prefs[Keys.SELECTED_SERVER_ID] ?: "in-mum-01"
        val currentNode = VpnServerCatalog.defaultNodes.firstOrNull { it.id == currentServerId }
        if (currentNode != null && !tier.includes(currentNode.requiredTier)) {
          prefs[Keys.SELECTED_SERVER_ID] = "in-mum-01"
        }
      }
    }
  }

  suspend fun setBillingCycle(cycle: BillingCycle) {
    safeEdit { it[Keys.BILLING_CYCLE] = cycle.id }
  }

  suspend fun applyCloudState(
    selectedServerId: String,
    protocol: VpnProtocol,
    dnsResolver: DnsResolverOption,
    malwareShieldEnabled: Boolean,
    adTrackerBlockerEnabled: Boolean,
    phishingGuardEnabled: Boolean,
    cryptoMinerGuardEnabled: Boolean,
    socialTrackerBlockerEnabled: Boolean,
    familySafeFilterEnabled: Boolean,
    dohEncryptedDnsEnabled: Boolean,
    killSwitchEnabled: Boolean,
    dnsLeakProtectionEnabled: Boolean,
    ipv6LeakGuardEnabled: Boolean,
    autoConnectOnLaunch: Boolean,
    mtuSize: Int,
    favoriteServerIds: Set<String>,
    bypassedPackages: Set<String>,
    customBlockedDomains: Set<String>,
    customAllowedDomains: Set<String>,
    designTheme: AppDesignTheme,
    subscriptionTier: SubscriptionTier,
    billingCycle: BillingCycle
  ) {
    safeEdit { prefs ->
      prefs[Keys.SELECTED_SERVER_ID] = selectedServerId
      prefs[Keys.PROTOCOL] = protocol.name
      prefs[Keys.DNS_RESOLVER] = dnsResolver.id
      prefs[Keys.MALWARE_SHIELD] = malwareShieldEnabled
      prefs[Keys.AD_TRACKER_BLOCKER] = adTrackerBlockerEnabled
      prefs[Keys.PHISHING_GUARD] = phishingGuardEnabled
      prefs[Keys.CRYPTO_MINER_GUARD] = cryptoMinerGuardEnabled
      prefs[Keys.SOCIAL_TRACKER_BLOCKER] = socialTrackerBlockerEnabled
      prefs[Keys.FAMILY_SAFE_FILTER] = familySafeFilterEnabled
      prefs[Keys.DOH_ENCRYPTED_DNS] = dohEncryptedDnsEnabled
      prefs[Keys.KILL_SWITCH] = killSwitchEnabled
      prefs[Keys.DNS_LEAK_PROTECTION] = dnsLeakProtectionEnabled
      prefs[Keys.IPV6_LEAK_GUARD] = ipv6LeakGuardEnabled
      prefs[Keys.AUTO_CONNECT] = autoConnectOnLaunch
      prefs[Keys.MTU_SIZE] = mtuSize.coerceIn(576, 1500)
      prefs[Keys.FAVORITE_SERVERS] = favoriteServerIds
      prefs[Keys.BYPASSED_PACKAGES] = bypassedPackages
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = customBlockedDomains
      prefs[Keys.CUSTOM_ALLOWED_DOMAINS] = customAllowedDomains
      prefs[Keys.DESIGN_THEME] = designTheme.id
      prefs[Keys.SUBSCRIPTION_TIER] = subscriptionTier.id
      prefs[Keys.BILLING_CYCLE] = billingCycle.id
    }
  }

  private companion object {
    const val TAG = "VpnPrefsRepo"
  }
}
