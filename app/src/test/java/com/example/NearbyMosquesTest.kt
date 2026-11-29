package com.example

import android.app.Application
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.example.ui.NearbyMosques
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NearbyMosquesTest {
  private val app: Application = ApplicationProvider.getApplicationContext()
  private val connectivity = app.getSystemService(ConnectivityManager::class.java)

  @Test fun offlineSearchDoesNotLaunchMaps() {
    shadowOf(connectivity).setActiveNetworkInfo(null)
    assertEquals(R.string.mosques_offline, NearbyMosques.open(app))
    assertNull(shadowOf(app).nextStartedActivity)
  }

  @Test fun onlineSearchOpensTheGoogleMapsNearbyQuery() {
    val network = checkNotNull(connectivity.activeNetwork)
    val capabilities = ShadowNetworkCapabilities.newInstance()
    shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    shadowOf(connectivity).setNetworkCapabilities(network, capabilities)
    assertNull(NearbyMosques.open(app))
    val launched = checkNotNull(shadowOf(app).nextStartedActivity)
    assertEquals(Intent.ACTION_VIEW, launched.action)
    assertEquals("com.google.android.apps.maps", launched.`package`)
    val url = checkNotNull(launched.data)
    assertEquals("https", url.scheme)
    assertEquals("www.google.com", url.host)
    assertEquals("/maps/search/", url.path)
    assertEquals("1", url.getQueryParameter("api"))
    assertEquals("mosques near me", url.getQueryParameter("query"))
  }
}
