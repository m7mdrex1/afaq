package com.example.donate

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Direct (APK) build: no Google Play Billing — the donation feature is hidden entirely. */
object Donations {
  const val isAvailable = false
  private val _state = MutableStateFlow<DonationState>(DonationState.Unavailable)
  val state: StateFlow<DonationState> = _state
  fun connect(context: Context) {}
  fun purchase(activity: Activity, productId: String) {}
  fun clearResult() {}
}
