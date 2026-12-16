package com.example

import com.example.model.SubscriptionTier
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

  @Test
  fun `subscription tier entitlements enforce free and paid plans`() {
    assertTrue(SubscriptionTier.FREE.includes(SubscriptionTier.FREE))
    assertFalse(SubscriptionTier.FREE.includes(SubscriptionTier.PRO))
    assertFalse(SubscriptionTier.FREE.includes(SubscriptionTier.ULTRA))

    assertTrue(SubscriptionTier.PRO.includes(SubscriptionTier.FREE))
    assertTrue(SubscriptionTier.PRO.includes(SubscriptionTier.PRO))
    assertFalse(SubscriptionTier.PRO.includes(SubscriptionTier.ULTRA))

    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.FREE))
    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.PRO))
    assertTrue(SubscriptionTier.ULTRA.includes(SubscriptionTier.ULTRA))
  }
}
