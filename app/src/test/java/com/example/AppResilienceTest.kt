package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.billing.PlayBillingManager
import com.example.data.VpnPreferencesRepository
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AppDesignTheme
import com.example.model.BillingCycle
import com.example.model.SecurityPreset
import com.example.model.SubscriptionTier
import com.example.ui.VpnViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.TanmayVpnTheme
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppResilienceTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `preferences repository recovers gracefully from corrupted datastore file and clamps mtu`() =
    runBlocking {
      val context: Context = ApplicationProvider.getApplicationContext()
      val datastoreDir = File(context.filesDir, "datastore")
      datastoreDir.mkdirs()
      val prefsFile = File(datastoreDir, "tanmay_vpn_prefs.preferences_pb")
      prefsFile.writeBytes(byteArrayOf(0x01, 0x7F, -1, 0x55, 0x00, 0x3A, -42))

      val repo = VpnPreferencesRepository(context)
      val recovered = repo.settingsFlow.first()
      assertEquals("in-mum-01", recovered.selectedServerId)
      assertTrue(recovered.mtuSize in 576..1500)

      repo.setMtuSize(200)
      assertEquals(576, repo.settingsFlow.first().mtuSize)

      repo.setMtuSize(9000)
      assertEquals(1500, repo.settingsFlow.first().mtuSize)
    }

  @Test
  fun `play billing manager handles absent play store service without crashing`() {
    val context: Context = ApplicationProvider.getApplicationContext()
    val notices = mutableListOf<String>()
    val manager = PlayBillingManager(
      context = context,
      onEntitledTierChanged = {},
      onBillingNotice = { notices.add(it) }
    )

    manager.startConnection()
    manager.refreshPurchases()

    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    manager.launchSubscriptionPurchase(activity, SubscriptionTier.FREE, BillingCycle.MONTHLY)
    manager.launchSubscriptionPurchase(activity, SubscriptionTier.PRO, BillingCycle.ANNUAL)
    manager.endConnection()

    assertTrue(notices.isNotEmpty())
  }

  @Test
  fun `vpn viewmodel initializes and executes core actions safely under robolectric`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)

    viewModel.prepareVpnIntent()
    viewModel.applySecurityPreset(SecurityPreset.BALANCED)
    viewModel.setMtuSize(1360)
    val report = viewModel.buildShareableSecurityReport()
    assertTrue(report.contains("TANMAY VPN"))

    viewModel.disconnectVpn()
    viewModel.clearUiNotice()
    assertNotNull(viewModel.networkAudit.value)
  }

  @Test
  fun `firestore error handler formats payload safely even when auth is uninitialized`() {
    val payload = handleFirestoreError(
      exception = IllegalStateException("Simulated offline permission failure"),
      operationType = OperationType.GET,
      path = "users/test-uid/config/vpn"
    )
    val json = org.json.JSONObject(payload)
    assertEquals("Simulated offline permission failure", json.getString("error"))
    assertEquals("users/test-uid/config/vpn", json.getString("path"))
    assertEquals("get", json.getString("operationType"))
  }

  @Test
  fun `auth screen renders gracefully without crashing when credential manager is checked`() {
    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        AuthScreen(onAuthSuccess = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("TANMAY VPN").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
  }
}
