package com.example

import com.example.donate.DonationRules
import com.example.donate.StoreProduct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DonationRulesTest {
  @Test fun eligibleOnlyAfterEnoughDaysAndPrayers() {
    assertTrue(DonationRules.nudgeEligible(true, 21, 30, dismissed = false, supporter = false))
    assertFalse(DonationRules.nudgeEligible(true, 20, 500, false, false))
    assertFalse(DonationRules.nudgeEligible(true, 100, 29, false, false))
    assertFalse(DonationRules.nudgeEligible(true, 0, 0, false, false))
  }

  @Test fun dismissedSupporterOrUnavailableNeverShows() {
    assertFalse(DonationRules.nudgeEligible(true, 50, 200, dismissed = true, supporter = false))
    assertFalse(DonationRules.nudgeEligible(true, 50, 200, dismissed = false, supporter = true))
    assertFalse(DonationRules.nudgeEligible(false, 50, 200, false, false))
  }

  @Test fun priceListKeepsOrderAndUsesPlayPrices() {
    val out = DonationRules.toOptions(listOf(
      StoreProduct("support_10", "IQD 13,000", 13_000_000_000),
      StoreProduct("support_1", "IQD 1,300", 1_300_000_000),
      StoreProduct("other_item", "$9", 9_000_000),
      StoreProduct("support_5", null, 0),
      StoreProduct("support_3", "IQD 3,900", 3_900_000_000),
    ))
    assertEquals(listOf("support_1", "support_3", "support_10"), out.map { it.productId })
    assertEquals("IQD 1,300", out[0].formattedPrice)
    assertEquals(13_000_000_000, out[2].priceMicros)
  }

  @Test fun emptyWhenNoProducts() {
    assertTrue(DonationRules.toOptions(emptyList()).isEmpty())
  }
}
