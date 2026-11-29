package com.example.donate

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One "Support Afaq" amount, with the localized price string coming from Google Play. */
data class DonationOption(val productId: String, val formattedPrice: String, val priceMicros: Long)

/** Raw product as returned by the store (kept free of Play classes so it is unit-testable). */
data class StoreProduct(val productId: String, val formattedPrice: String?, val priceMicros: Long)

sealed interface DonationState {
  data object Idle : DonationState
  data object Loading : DonationState
  /** Billing ready and products found. */
  data class Ready(val options: List<DonationOption>) : DonationState
  /** Billing missing / Play Store unavailable / products not configured. */
  data object Unavailable : DonationState
  data object Pending : DonationState
  data object ThankYou : DonationState
  data class Error(val code: Int) : DonationState
}

object DonationRules {
  /** One-time consumable in-app products (Play Console), in display order. */
  val PRODUCT_IDS = listOf("support_1", "support_3", "support_5", "support_10")

  const val MIN_DAYS = 21
  const val MIN_PRAYERS = 30

  /** The single gentle nudge on the prayer screen: once ever, only for real, long-time users. */
  fun nudgeEligible(available: Boolean, distinctDays: Int, prayersMarked: Int, dismissed: Boolean, supporter: Boolean): Boolean =
    available && !dismissed && !supporter && distinctDays >= MIN_DAYS && prayersMarked >= MIN_PRAYERS

  /** Store products → options: only known IDs, only those with a price, in [PRODUCT_IDS] order. */
  fun toOptions(products: List<StoreProduct>): List<DonationOption> {
    val byId = products.filter { !it.formattedPrice.isNullOrBlank() }.associateBy { it.productId }
    return PRODUCT_IDS.mapNotNull { id -> byId[id]?.let { DonationOption(id, it.formattedPrice!!, it.priceMicros) } }
  }
}

/** Usage counters and flags, kept in the app's existing settings prefs. */
object DonationPrefs {
  private const val PREFS = "nur_prayer_settings"
  private const val K_FIRST = "don_first_use_day"
  private const val K_LAST = "don_last_use_day"
  private const val K_DAYS = "don_use_days"
  private const val K_DISMISSED = "don_nudge_dismissed"
  private const val K_SUPPORTER = "don_supporter"

  private fun p(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
  private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  /** Counts distinct days the app was opened (call when the prayer screen is shown). */
  fun recordUse(c: Context) {
    val t = today(); val sp = p(c)
    if (sp.getString(K_LAST, null) == t) return
    sp.edit().apply {
      if (!sp.contains(K_FIRST)) putString(K_FIRST, t)
      putString(K_LAST, t)
      putInt(K_DAYS, sp.getInt(K_DAYS, 0) + 1)
    }.apply()
  }

  fun distinctDays(c: Context): Int = p(c).getInt(K_DAYS, 0)
  fun firstUseDay(c: Context): String? = p(c).getString(K_FIRST, null)
  fun nudgeDismissed(c: Context): Boolean = p(c).getBoolean(K_DISMISSED, false)
  fun dismissNudge(c: Context) { p(c).edit().putBoolean(K_DISMISSED, true).apply() }
  fun isSupporter(c: Context): Boolean = p(c).getBoolean(K_SUPPORTER, false)
  fun setSupporter(c: Context) { p(c).edit().putBoolean(K_SUPPORTER, true).putBoolean(K_DISMISSED, true).apply() }
}
