package com.example.donate

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Play build: donations are OFF for now — Google Payments merchant accounts are not available in Iraq.
 *  To turn them back on: restore docs/disabled-billing/Donations-play-billing.kt.txt here and re-enable billing-ktx. */
object Donations {
  const val isAvailable = false
  private val _state = MutableStateFlow<DonationState>(DonationState.Unavailable)
  val state: StateFlow<DonationState> = _state
  fun connect(context: Context) {}
  fun purchase(activity: Activity, productId: String) {}
  fun clearResult() {}
}
