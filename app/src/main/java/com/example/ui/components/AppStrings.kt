package com.example.ui.components

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Resolve labels from the selected app language even when the host uses another language. */
@Composable
internal fun appStringResource(@StringRes id: Int, isArabic: Boolean, vararg formatArgs: Any): String {
  val context = LocalContext.current
  val configuration = LocalConfiguration.current
  val localized = remember(context, configuration, isArabic) {
    val override = Configuration(configuration)
    override.setLocale(Locale.forLanguageTag(if (isArabic) "ar" else "en"))
    context.createConfigurationContext(override)
  }
  return localized.getString(id, *formatArgs)
}
