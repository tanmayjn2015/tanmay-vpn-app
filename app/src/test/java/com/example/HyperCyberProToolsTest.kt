package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.FirewallAction
import com.example.data.FirewallProtocol
import com.example.data.HyperCyberProTools
import com.example.data.WifiSecurityMode
import com.example.model.AppDesignTheme
import com.example.ui.components.HyperCyberProCard
import com.example.ui.theme.TanmayVpnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HyperCyberProToolsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `wifi risk evaluator scores open public network critical and wpa3 private low`() {
    val openPublic = HyperCyberProTools.evaluateWifiSecurityProfile(
      mode = WifiSecurityMode.OPEN,
      isPublicNetwork = true,
      hasCaptivePortal = true,
      isHiddenSsid = false
    )
    assertEquals(100, openPublic.riskScore)
    assertEquals("CRITICAL", openPublic.riskLevel)

    val wpa3Private = HyperCyberProTools.evaluateWifiSecurityProfile(
      mode = WifiSecurityMode.WPA3,
      isPublicNetwork = false,
      hasCaptivePortal = false,
      isHiddenSsid = false
    )
    assertEquals(8, wpa3Private.riskScore)
    assertEquals("LOW", wpa3Private.riskLevel)
  }

  @Test
  fun `vpn transfer calculator compares wireguard and openvpn overhead accurately`() {
    val result = HyperCyberProTools.calculateTransferAndDataPlan(
      fileSizeMb = 1000.0,
      linkSpeedMbps = 80.0,
      dailyVpnHours = 2.0
    )
    assertTrue(result.isSuccess)
    val report = result.getOrThrow()
    assertEquals(100.0, report.rawTransferSeconds, 0.01)
    assertTrue(report.wireGuardSeconds < report.openVpnSeconds)
    assertTrue(report.wireGuardOverheadMb < report.openVpnOverheadMb)

    assertTrue(HyperCyberProTools.calculateTransferAndDataPlan(-5.0, 50.0).isFailure)
  }

  @Test
  fun `firewall generator validates cidr and emits iptables nftables and ufw rules`() {
    val ok = HyperCyberProTools.generateFirewallRules(
      rawTarget = "203.0.113.0/24",
      rawPort = "443",
      protocol = FirewallProtocol.TCP,
      action = FirewallAction.DROP
    )
    assertTrue(ok.isSuccess)
    val r = ok.getOrThrow()
    assertTrue(r.iptablesCmd.contains("iptables -A INPUT -s 203.0.113.0/24 -p tcp --dport 443 -j DROP"))
    assertTrue(r.nftablesCmd.contains("nft add rule inet filter input"))
    assertTrue(r.ufwCmd.contains("ufw deny from 203.0.113.0/24 to any port 443 proto tcp"))

    assertTrue(
      HyperCyberProTools.generateFirewallRules("999.0.0.1", "443", FirewallProtocol.TCP, FirewallAction.DROP).isFailure
    )
    assertTrue(
      HyperCyberProTools.generateFirewallRules("10.0.0.0/8", "70000", FirewallProtocol.TCP, FirewallAction.DROP).isFailure
    )
  }

  @Test
  fun `crack time matrix email dns audit ipv6 inspector and ioc extractor work accurately`() {
    val weak = HyperCyberProTools.calculateCrackTimeMatrix("1234")
    val strong = HyperCyberProTools.calculateCrackTimeMatrix("Tr0ub4dor&3!TanmayVPN#2026")
    assertTrue(weak.entropyBits < strong.entropyBits)
    assertEquals(4, strong.estimates.size)

    val badEmail = HyperCyberProTools.auditEmailDnsPolicy("v=spf1 +all", "v=DMARC1; p=none", "")
    assertTrue(badEmail.defenseScore < 30)
    assertEquals("UNSAFE (+all)", badEmail.spfStatus)

    val ipv6 = HyperCyberProTools.inspectIpv6Address("2001:db8::1").getOrThrow()
    assertEquals("2001:0db8:0000:0000:0000:0000:0000:0001", ipv6.expanded)
    assertEquals("HIGH", ipv6.leakRisk)

    val iocs = HyperCyberProTools.extractIocsFromText(
      "Alert 185.220.101.4 bad.xyz admin@phish.org CVE-2024-3094 e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    )
    assertEquals(listOf("185.220.101.4"), iocs.ipv4Addresses)
    assertEquals(listOf("bad.xyz"), iocs.domains)
    assertEquals(listOf("admin@phish.org"), iocs.emails)
    assertEquals(listOf("CVE-2024-3094"), iocs.cves)
    assertEquals(1, iocs.hashes.size)
  }

  @Test
  fun `hyper cyber pro card switches across all 8 tool modules interactively`() {
    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          HyperCyberProCard()
        }
      }
    }
    composeTestRule.onNodeWithTag("wifi_risk_evaluator_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pro_tool_chip_speed").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("calc_transfer_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("calc_transfer_result_box").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pro_tool_chip_firewall").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("fw_generate_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("fw_result_box").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pro_tool_chip_crack").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("crack_matrix_result_box").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pro_tool_chip_email").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("audit_email_dns_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("email_dns_result_box").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pro_tool_chip_ipv6").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("inspect_ipv6_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("ipv6_result_box").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pro_tool_chip_headers").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("hardening_snippet_box").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pro_tool_chip_ioc").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("extract_iocs_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("ioc_result_box").performScrollTo().assertIsDisplayed()
  }
}
