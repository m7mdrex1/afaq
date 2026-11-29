package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.annotation.StringRes
import com.example.R

object NearbyMosques {
  @StringRes
  fun open(context: Context): Int? {
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val network = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
    if (network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) != true) {
      return R.string.mosques_offline
    }

    // Maps uses its own location access for this search. Afaq does not pass coordinates.
    val url = Uri.parse("https://www.google.com/maps/search/").buildUpon()
      .appendQueryParameter("api", "1")
      .appendQueryParameter("query", "mosques near me")
      .build()
    val view = Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
      try {
        context.startActivity(Intent(view).setPackage("com.google.android.apps.maps"))
      } catch (_: ActivityNotFoundException) {
        context.startActivity(view)
      }
      null
    } catch (_: ActivityNotFoundException) {
      R.string.mosques_unavailable
    }
  }
}
