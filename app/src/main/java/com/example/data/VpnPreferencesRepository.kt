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
import com.example.model.DnsResolverOption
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
    val KILL_SWITCH = booleanPreferencesKey("kill_switch")
    val DNS_LEAK_PROTECTION = booleanPreferencesKey("dns_leak_protection")
    val IPV6_LEAK_GUARD = booleanPreferencesKey("ipv6_leak_guard")
    val AUTO_CONNECT = booleanPreferencesKey("auto_connect")
    val MTU_SIZE = intPreferencesKey("mtu_size")
    val FAVORITE_SERVERS = stringSetPreferencesKey("favorite_servers")
    val BYPASSED_PACKAGES = stringSetPreferencesKey("bypassed_packages")
    val CUSTOM_BLOCKED_DOMAINS = stringSetPreferencesKey("custom_blocked_domains")
    val DESIGN_THEME = stringPreferencesKey("design_theme")
  }

  val settingsFlow: Flow<VpnSettingsState> = context.vpnDataStore.data.map { prefs ->
    VpnSettingsState(
      selectedServerId = prefs[Keys.SELECTED_SERVER_ID] ?: "in-mum-01",
      protocol = prefs[Keys.PROTOCOL]?.let { name ->
        VpnProtocol.entries.firstOrNull { it.name == name }
      } ?: VpnProtocol.WIREGUARD,
      dnsResolver = prefs[Keys.DNS_RESOLVER]?.let { id ->
        DnsResolverOption.entries.firstOrNull { it.id == id }
      } ?: DnsResolverOption.QUAD9,
      malwareShieldEnabled = prefs[Keys.MALWARE_SHIELD] ?: true,
      adTrackerBlockerEnabled = prefs[Keys.AD_TRACKER_BLOCKER] ?: true,
      phishingGuardEnabled = prefs[Keys.PHISHING_GUARD] ?: true,
      killSwitchEnabled = prefs[Keys.KILL_SWITCH] ?: true,
      dnsLeakProtectionEnabled = prefs[Keys.DNS_LEAK_PROTECTION] ?: true,
      ipv6LeakGuardEnabled = prefs[Keys.IPV6_LEAK_GUARD] ?: true,
      autoConnectOnLaunch = prefs[Keys.AUTO_CONNECT] ?: false,
      mtuSize = prefs[Keys.MTU_SIZE] ?: 1400,
      favoriteServerIds = prefs[Keys.FAVORITE_SERVERS]
        ?: setOf("in-mum-01", "sg-sin-01", "ch-zrh-01"),
      bypassedPackages = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet(),
      customBlockedDomains = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet(),
      designTheme = prefs[Keys.DESIGN_THEME]?.let { id ->
        AppDesignTheme.entries.firstOrNull { it.id == id }
      } ?: AppDesignTheme.OBSIDIAN_EMERALD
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
      val current = prefs[Keys.FAVORITE_SERVERS] ?: setOf("in-mum-01", "sg-sin-01", "ch-zrh-01")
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
    val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://")
      .substringBefore("/")
    if (clean.isBlank() || !clean.contains(".")) return
    context.vpnDataStore.edit { prefs ->
      val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current + clean
    }
  }

  suspend fun removeCustomBlockedDomain(domain: String) {
    context.vpnDataStore.edit { prefs ->
      val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
      prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current - domain
    }
  }

  suspend fun setDesignTheme(theme: AppDesignTheme) {
    context.vpnDataStore.edit { it[Keys.DESIGN_THEME] = theme.id }
  }
}
