package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.automation.AutoPilotSettings
import com.example.automation.AutoPilotUiState
import com.example.data.CyberForensicsTools
import com.example.model.AppDesignTheme
import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.ui.components.AutoPilotRulesAndLogCard
import com.example.ui.components.CyberForensicsCard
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
class CyberForensicsToolsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `totp matches RFC 6238 SHA1 test vector and parses otpauth URI`() {
    // RFC 6238 Appendix B test vector for ASCII "12345678901234567890" at T = 59s -> 94287082 (6-digit: 287082)
    val base32RfcSecret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
    val report = CyberForensicsTools.generateTotpReport(base32RfcSecret, epochSeconds = 59L).getOrThrow()
    assertEquals("287082", report.code)
    assertEquals("SHA1", report.algorithm)
    assertEquals(1, report.secondsRemaining)

    val uriReport = CyberForensicsTools.generateTotpReport(
      rawSecretOrUri = "otpauth://totp/TANMAYVPN:tanmayjn2015%40gmail.com?secret=$base32RfcSecret&issuer=TANMAYVPN&digits=8&period=30",
      epochSeconds = 59L
    ).getOrThrow()
    assertEquals("94287082", uriReport.code)
    assertEquals("TANMAYVPN", uriReport.issuer)
    assertEquals("tanmayjn2015@gmail.com", uriReport.accountLabel)
  }

  @Test
  fun `csp grader distinguishes strict vs unsafe policy`() {
    val strict = CyberForensicsTools.analyzeCspPolicy(
      "default-src 'self'; script-src 'self' 'strict-dynamic'; object-src 'none'; frame-ancestors 'none'; upgrade-insecure-requests"
    )
    assertEquals("A+", strict.grade)
    assertTrue(strict.score >= 95)

    val weak = CyberForensicsTools.analyzeCspPolicy(
      "script-src 'unsafe-inline' 'unsafe-eval' * http://cdn.example.com"
    )
    assertEquals("F", weak.grade)
    assertTrue(weak.score < 30)
    assertTrue(weak.warnings.size >= 4)
  }

  @Test
  fun `csv exporter produces valid escaped threat log csv`() {
    val logs = listOf(
      DnsLogEntry(
        id = 1L,
        domain = "malware.evil.test",
        action = DnsAction.BLOCKED_MALWARE,
        timestampMs = 1700000000000L,
        resolverIp = "9.9.9.9"
      ),
      DnsLogEntry(
        id = 2L,
        domain = "example.com",
        action = DnsAction.ALLOWED,
        timestampMs = 1700000005000L,
        resolverIp = "1.1.1.1"
      )
    )
    val csv = CyberForensicsTools.exportDnsLogsToCsv(logs)
    val lines = csv.lines()
    assertEquals(3, lines.size)
    assertEquals("id,timestamp_utc,domain,action,resolver_ip", lines[0])
    assertTrue(lines[1].contains("\"malware.evil.test\",BLOCKED_MALWARE"))
    assertTrue(lines[2].contains("\"example.com\",ALLOWED"))
  }

  @Test
  fun `forensics card ui renders totp csp and validates pem input`() {
    var selectedThreshold = 180
    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        androidx.compose.foundation.layout.Column(
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          AutoPilotRulesAndLogCard(
            state = AutoPilotUiState(settings = AutoPilotSettings(latencyThresholdMs = 180)),
            onToggleWifiLock = {},
            onToggleFastestNode = {},
            onToggleDnsOptimize = {},
            onToggleAutoHeal = {},
            onSelectLatencyThreshold = { selectedThreshold = it }
          )
          CyberForensicsCard()
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("autopilot_threshold_80").performScrollTo().performClick()
    assertEquals(80, selectedThreshold)

    composeTestRule.onNodeWithTag("totp_generate_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("totp_result_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("csp_grade_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("csp_result_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("pem_cert_input")
      .performScrollTo()
      .performTextReplacement("INVALID-CERT")
    composeTestRule.onNodeWithTag("pem_inspect_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Invalid X.509 PEM certificate", substring = true)
      .performScrollTo()
      .assertIsDisplayed()
  }
}
