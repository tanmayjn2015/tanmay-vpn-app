package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.DnsResolverOption
import com.example.model.SubscriptionTier
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vpnDataStore: DataStore<Preferences> by preferencesDataStore(name = "tanmay_vpn_prefs")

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

  val settingsFlow: Flow<VpnSettingsState> = context.vpnDataStore.data.map { prefs ->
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
      mtuSize = prefs[Keys.MTU_SIZE] ?: 1400,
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

  suspend fun setSelectedServer(serverId: String) {
    context.vpnDataStore.edit { it[Keys.SELECTED_SERVER_ID] = serverId }
  }

  suspend fun setProtocol(protocol: VpnProtocol) {
    context.vpnDataStore.edit { it[Keys.PROTOCOL] = protocol.name }
  }

  suspend fun setDnsResolver(resolver: DnsResolverOption) {
    context.vpnDataStore.edit { it[Keys.DNS_RESOLVER] = resolver.id }
  }

  suspend fun setMalwareShield(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.MALWARE_SHIELD] = enabled }
  }

  suspend fun setAdTrackerBlocker(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.AD_TRACKER_BLOCKER] = enabled }
  }

  suspend fun setPhishingGuard(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.PHISHING_GUARD] = enabled }
  }

  suspend fun setCryptoMinerGuard(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.CRYPTO_MINER_GUARD] = enabled }
  }

  suspend fun setSocialTrackerBlocker(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.SOCIAL_TRACKER_BLOCKER] = enabled }
  }

  suspend fun setFamilySafeFilter(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.FAMILY_SAFE_FILTER] = enabled }
  }

  suspend fun setDohEncryptedDns(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.DOH_ENCRYPTED_DNS] = enabled }
  }

  suspend fun setKillSwitch(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.KILL_SWITCH] = enabled }
  }

  suspend fun setDnsLeakProtection(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.DNS_LEAK_PROTECTION] = enabled }
  }

  suspend fun setIpv6LeakGuard(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.IPV6_LEAK_GUARD] = enabled }
  }

  suspend fun setAutoConnect(enabled: Boolean) {
    context.vpnDataStore.edit { it[Keys.AUTO_CONNECT] = enabled }
  }

  suspend fun setMtuSize(mtu: Int) {
    context.vpnDataStore.edit { it[Keys.MTU_SIZE] = mtu }
  }

  suspend fun toggleFavoriteServer(serverId: String) {
    context.vpnDataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_SERVERS] ?: setOf("in-mum-01", "us-sjc-01", "nl-ams-01")
      prefs[Keys.FAVORITE_SERVERS] =
        if (current.contains(serverId)) current - serverId else current + serverId
    }
  }

  suspend fun toggleBypassedPackage(packageName: String) {
    context.vpnDataStore.edit { prefs ->
      val current = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet()
      prefs[Keys.BYPASSED_PACKAGES] =
        if (current.contains(packageName)) current - packageName else current + packageName
    }
  }

  suspend fun addCustomBlockedDomain(domain: String) {
    val clean = cleanHostname(domain) ?: return
    context.vpnDataStore.edit { prefs ->
      val blocked = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      val allowed = prefs[Keys.CUSTOM_ALLOWED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = blocked + clean
      prefs[Keys.CUSTOM_ALLOWED_DOMAINS] = allowed - clean
    }
  }

  suspend fun removeCustomBlockedDomain(domain: String) {
    context.vpnDataStore.edit { prefs ->
      val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current - domain
    }
  }

  suspend fun addCustomAllowedDomain(domain: String) {
    val clean = cleanHostname(domain) ?: return
    context.vpnDataStore.edit { prefs ->
      val allowed = prefs[Keys.CUSTOM_ALLOWED_DOMAINS] ?: emptySet()
      val blocked = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_ALLOWED_DOMAINS] = allowed + clean
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = blocked - clean
    }
  }

  suspend fun removeCustomAllowedDomain(domain: String) {
    context.vpnDataStore.edit { prefs ->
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
    context.vpnDataStore.edit { it[Keys.DESIGN_THEME] = theme.id }
  }

  suspend fun setSubscriptionTier(tier: SubscriptionTier) {
    context.vpnDataStore.edit { prefs ->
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
    context.vpnDataStore.edit { it[Keys.BILLING_CYCLE] = cycle.id }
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
    context.vpnDataStore.edit { prefs ->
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
      prefs[Keys.MTU_SIZE] = mtuSize
      prefs[Keys.FAVORITE_SERVERS] = favoriteServerIds
      prefs[Keys.BYPASSED_PACKAGES] = bypassedPackages
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = customBlockedDomains
      prefs[Keys.CUSTOM_ALLOWED_DOMAINS] = customAllowedDomains
      prefs[Keys.DESIGN_THEME] = designTheme.id
      prefs[Keys.SUBSCRIPTION_TIER] = subscriptionTier.id
      prefs[Keys.BILLING_CYCLE] = billingCycle.id
    }
  }
}
