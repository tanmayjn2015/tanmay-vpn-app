package com.example

import android.util.Base64
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.AdvancedCyberTools
import com.example.data.VpnServerCatalog
import com.example.model.AppDesignTheme
import com.example.music.SynthSongGenerator
import com.example.ui.components.AdvancedCyberToolkitCard
import com.example.ui.theme.TanmayVpnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdvancedCyberToolsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `codec inspector encodes base64 url and hex bytes accurately`() {
    val encodedSample = Base64.encodeToString("TanmayShield".toByteArray(), Base64.NO_WRAP)
    val report = AdvancedCyberTools.analyzeAndTransformCodec(encodedSample)
    assertTrue(report.decodedAttempt.contains("TanmayShield"))
    assertFalse(report.hexPreview.isBlank())

    val plainReport = AdvancedCyberTools.analyzeAndTransformCodec("VPN Key 123")
    assertEquals("RlBOIEtleSAxMjM=".length, plainReport.base64Encoded.length)
    assertTrue(plainReport.urlEncoded.contains("VPN+Key+123"))
  }

  @Test
  fun `jwt auditor detects insecure alg none and expired tokens`() {
    val headerNone = Base64.encodeToString(
      """{"alg":"none","typ":"JWT"}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
    )
    val expiredPayload = Base64.encodeToString(
      """{"sub":"user-9","iss":"test","exp":1500000000}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
    )
    val forgedToken = "$headerNone.$expiredPayload."
    val audit = AdvancedCyberTools.auditJwtToken(forgedToken).getOrThrow()

    assertEquals("none", audit.algorithm)
    assertTrue(audit.isExpired)
    assertEquals("F", audit.securityGrade)
    assertTrue(audit.warnings.any { it.contains("alg=none") })

    val headerRs = Base64.encodeToString(
      """{"alg":"RS256","typ":"JWT"}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
    )
    val futureExp = (System.currentTimeMillis() / 1000L) + 3600L
    val validPayload = Base64.encodeToString(
      """{"sub":"tanmay","iss":"firebase","exp":$futureExp}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
    )
    val validAudit = AdvancedCyberTools.auditJwtToken("$headerRs.$validPayload.sig123").getOrThrow()
    assertEquals("A+", validAudit.securityGrade)
    assertFalse(validAudit.isExpired)
  }

  @Test
  fun `ip classifier identifies cgnat private and public ipv4 and ipv6`() {
    val cgnat = AdvancedCyberTools.classifyIpAddress("100.64.12.8").getOrThrow()
    assertTrue(cgnat.isPrivateOrReserved)
    assertTrue(cgnat.scopeLabel.contains("Carrier-Grade NAT"))

    val publicDns = AdvancedCyberTools.classifyIpAddress("1.1.1.1").getOrThrow()
    assertFalse(publicDns.isPrivateOrReserved)
    assertTrue(publicDns.scopeLabel.contains("Public"))

    val ipv6 = AdvancedCyberTools.classifyIpAddress("2606:4700:4700::1111").getOrThrow()
    assertTrue(ipv6.versionLabel.contains("IPv6"))
    assertFalse(ipv6.isPrivateOrReserved)
  }

  @Test
  fun `typosquatting detector flags lookalike brand and punycode domains`() {
    val risky = AdvancedCyberTools.analyzeTyposquattingAndBrandRisk("paypal-security-verify.top")
    assertTrue(risky.riskScore >= 60)
    assertEquals("HIGH SPOOF RISK", risky.verdict)
    assertTrue(risky.findings.any { it.contains("paypal") })

    val idn = AdvancedCyberTools.analyzeTyposquattingAndBrandRisk("xn--pple-43d.com")
    assertTrue(idn.riskScore >= 45)
    assertTrue(idn.findings.any { it.contains("Punycode") })

    val legit = AdvancedCyberTools.analyzeTyposquattingAndBrandRisk("cloudflare.com")
    assertEquals("LOW RISK", legit.verdict)
  }

  @Test
  fun `mac inspector detects hardware vendor oui and private randomized macs`() {
    val apple = AdvancedCyberTools.inspectMacAddress("A4:83:E7:11:22:33")
    assertTrue(apple.isValid)
    assertTrue(apple.vendorName.contains("Apple"))

    val randomized = AdvancedCyberTools.inspectMacAddress("DA:A1:19:01:02:03")
    assertTrue(randomized.isValid)
    assertTrue(randomized.addressScope.contains("Locally Administered"))

    val bad = AdvancedCyberTools.inspectMacAddress("not-a-mac")
    assertFalse(bad.isValid)
  }

  @Test
  fun `wireguard curve25519 keypair generator emits valid 32 byte base64 keys`() {
    val pair = AdvancedCyberTools.generateWireGuardKeyPair()
    val privBytes = Base64.decode(pair.privateKeyBase64, Base64.DEFAULT)
    val pubBytes = Base64.decode(pair.publicKeyBase64, Base64.DEFAULT)
    val pskBytes = Base64.decode(pair.presharedKeyBase64, Base64.DEFAULT)

    assertEquals(32, privBytes.size)
    assertEquals(32, pubBytes.size)
    assertEquals(32, pskBytes.size)
    assertFalse(pair.privateKeyBase64 == pair.publicKeyBase64)
  }

  @Test
  fun `expanded fleet and music catalog contain expected free items`() {
    assertTrue(VpnServerCatalog.defaultNodes.size >= 46)
    assertTrue(SynthSongGenerator.builtInSongs.size >= 10)
  }

  @Test
  fun `advanced cyber toolkit composable runs all 6 interactive tools cleanly`() {
    val futureExp = (System.currentTimeMillis() / 1000L) + 7200L
    val hdr = Base64.encodeToString(
      """{"alg":"RS256","typ":"JWT"}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
    )
    val pld = Base64.encodeToString(
      """{"sub":"tanmayjn2015@gmail.com","exp":$futureExp}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
    )
    val sampleJwt = "$hdr.$pld.signature"

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          AdvancedCyberToolkitCard()
        }
      }
    }

    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("codec_inspect_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("codec_result_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("jwt_input").performScrollTo().performTextInput(sampleJwt)
    composeTestRule.onNodeWithTag("jwt_audit_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("jwt_result_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("ip_classify_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("ip_classify_result_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("typosquat_scan_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("typosquat_result_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("mac_lookup_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("mac_lookup_result_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("wg_generate_keypair_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("wg_keypair_result_card").performScrollTo().assertIsDisplayed()
  }
}
