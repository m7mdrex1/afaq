package com.example.data

import android.content.Context
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationMethod
import com.example.data.model.CalculationSettings
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.data.model.PrayerAlert
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation

/**
 * Persists the user's location and calculation settings so they survive app restarts,
 * reboots, and are available to background alarm receivers (which have no ViewModel).
 */
object SettingsStore {
  private const val PREFS = "nur_prayer_settings"
  private const val SILENT_PRAYERS = "s_adhan_silent_prayers"

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun loadLocation(context: Context): UserLocation {
    val p = prefs(context)
    if (!p.contains("loc_lat")) return UserLocation.DEFAULT
    return UserLocation(
      cityName = p.getString("loc_city", UserLocation.DEFAULT.cityName) ?: UserLocation.DEFAULT.cityName,
      countryName = p.getString("loc_country", "") ?: "",
      latitude = Double.fromBits(p.getLong("loc_lat", UserLocation.DEFAULT.latitude.toBits())),
      longitude = Double.fromBits(p.getLong("loc_lng", UserLocation.DEFAULT.longitude.toBits())),
      isGps = p.getBoolean("loc_gps", false),
      timeZoneId = p.getString("loc_tz", UserLocation.DEFAULT.timeZoneId) ?: UserLocation.DEFAULT.timeZoneId
    )
  }

  fun saveLocation(context: Context, loc: UserLocation) {
    prefs(context).edit()
      .putString("loc_city", loc.cityName)
      .putString("loc_country", loc.countryName)
      .putLong("loc_lat", loc.latitude.toBits())
      .putLong("loc_lng", loc.longitude.toBits())
      .putBoolean("loc_gps", loc.isGps)
      .putString("loc_tz", loc.timeZoneId)
      .apply()
  }

  private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
    name?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: default

  fun loadSettings(context: Context): CalculationSettings {
    val p = prefs(context)
    val d = CalculationSettings()
    if (!p.contains("s_method")) return d
    val silentPrayers = p.getStringSet(SILENT_PRAYERS, null)
    val legacySilentEnabled = silentPrayers == null && p.getBoolean("s_adhan_silent", false)
    return CalculationSettings(
      method = enumOr(p.getString("s_method", null), d.method),
      juristicMethod = enumOr(p.getString("s_juristic", null), d.juristicMethod),
      methodChosenManually = p.getBoolean("s_method_manual", false),
      asrChosenManually = p.getBoolean("s_asr_manual", false),
      highLatitudeRule = enumOr(p.getString("s_highlat", null), d.highLatitudeRule),
      adhanSound = enumOr(p.getString("s_sound", null), d.adhanSound),
      customAdhanUri = p.getString("s_custom_uri", null),
      customAdhanName = p.getString("s_custom_name", null),
      is24HourFormat = p.getBoolean("s_24h", d.is24HourFormat),
      hijriAdjustmentDays = p.getInt("s_hijri_adj", d.hijriAdjustmentDays),
      showEnglishTranslation = p.getBoolean("s_show_en", d.showEnglishTranslation),
      preAdhanReminderEnabled = p.getBoolean("s_pre_adhan", d.preAdhanReminderEnabled),
      followUpReminderEnabled = p.getBoolean("s_follow_up", d.followUpReminderEnabled),
      fajrOffsetMinutes = p.getInt("s_off_fajr", 0),
      dhuhrOffsetMinutes = p.getInt("s_off_dhuhr", 0),
      asrOffsetMinutes = p.getInt("s_off_asr", 0),
      maghribOffsetMinutes = p.getInt("s_off_maghrib", 0),
      ishaOffsetMinutes = p.getInt("s_off_isha", 0),
      notificationsEnabled = PrayerType.entries.associateWith { p.getBoolean("s_notif_${it.name}", true) },
      jumaReminderEnabled = p.getBoolean("s_juma", d.jumaReminderEnabled),
      adhanInSilentMode = PrayerAlert.entries.filterTo(mutableSetOf()) {
        legacySilentEnabled || silentPrayers?.contains(it.name) == true
      },
      iqamaEnabled = p.getBoolean("s_iqama_enabled", d.iqamaEnabled),
      iqamaDelays = PrayerAlert.entries.filter { p.contains("s_iqama_${it.name}") }
        .associateWith { p.getInt("s_iqama_${it.name}", it.defaultIqamaMinutes) },
      prioritizeAlarmTiming = p.getBoolean("s_alarm_clock_priority", d.prioritizeAlarmTiming)
    )
  }

  fun saveSettings(context: Context, s: CalculationSettings) {
    val e = prefs(context).edit()
      .putString("s_method", s.method.name)
      .putString("s_juristic", s.juristicMethod.name)
      .putBoolean("s_method_manual", s.methodChosenManually)
      .putBoolean("s_asr_manual", s.asrChosenManually)
      .putString("s_highlat", s.highLatitudeRule.name)
      .putString("s_sound", s.adhanSound.name)
      .putString("s_custom_uri", s.customAdhanUri)
      .putString("s_custom_name", s.customAdhanName)
      .putBoolean("s_24h", s.is24HourFormat)
      .putInt("s_hijri_adj", s.hijriAdjustmentDays)
      .putBoolean("s_show_en", s.showEnglishTranslation)
      .putBoolean("s_pre_adhan", s.preAdhanReminderEnabled)
      .putBoolean("s_follow_up", s.followUpReminderEnabled)
      .putInt("s_off_fajr", s.fajrOffsetMinutes)
      .putInt("s_off_dhuhr", s.dhuhrOffsetMinutes)
      .putInt("s_off_asr", s.asrOffsetMinutes)
      .putInt("s_off_maghrib", s.maghribOffsetMinutes)
      .putInt("s_off_isha", s.ishaOffsetMinutes)
      .putBoolean("s_juma", s.jumaReminderEnabled)
      .putStringSet(SILENT_PRAYERS, s.adhanInSilentMode.mapTo(mutableSetOf()) { it.name })
      .putBoolean("s_iqama_enabled", s.iqamaEnabled)
      .putBoolean("s_alarm_clock_priority", s.prioritizeAlarmTiming)
    for (prayer in PrayerAlert.entries) {
      val key = "s_iqama_${prayer.name}"
      if (prayer in s.iqamaDelays) e.putInt(key, s.iqamaDelay(prayer)) else e.remove(key)
    }
    s.notificationsEnabled.forEach { (type, on) -> e.putBoolean("s_notif_${type.name}", on) }
    e.apply()
  }

  // ---- UI language (needed by background notifications, which have no UI state) ----
  fun isArabic(context: Context): Boolean =
    prefs(context).getBoolean("ui_is_arabic", java.util.Locale.getDefault().language == "ar")
  fun setArabic(context: Context, value: Boolean) {
    prefs(context).edit().putBoolean("ui_is_arabic", value).apply()
    com.example.widget.refreshWorshipWidgets(context)
  }

  // ---- Scheduler bookkeeping (shown in the notification status card) ----
  fun saveScheduledAdhan(context: Context, nextAdhanMillis: Long, nextAdhanType: String?) {
    prefs(context).edit()
      .putLong("sched_adhan_at", nextAdhanMillis)
      .putString("sched_adhan_type", nextAdhanType)
      .apply()
  }
  fun scheduledAdhanAt(context: Context): Long = prefs(context).getLong("sched_adhan_at", 0L)
  fun scheduledAdhanType(context: Context): String? = prefs(context).getString("sched_adhan_type", null)

  fun deliveredIqamas(context: Context): Set<String> =
    prefs(context).getStringSet("delivered_iqamas", emptySet()).orEmpty()

  @Synchronized
  fun claimIqama(context: Context, occurrenceKey: String): Boolean {
    val delivered = deliveredIqamas(context)
    if (occurrenceKey in delivered) return false
    val recent = (delivered + occurrenceKey).sorted().takeLast(40).toSet()
    prefs(context).edit().putStringSet("delivered_iqamas", recent).apply()
    return true
  }

  /**
   * Idempotency guard for notification action buttons: returns true only the first time a
   * given reminder instance is answered (protects against double taps / replayed intents).
   */
  @Synchronized
  fun claimReminderAnswer(context: Context, instanceId: String): Boolean {
    val p = prefs(context)
    val done = (p.getString("answered_reminders", "") ?: "").split('\n').filter { it.isNotEmpty() }
    if (instanceId in done) return false
    // ordered list; keep only the most recent entries
    val updated = (done + instanceId).takeLast(40).joinToString("\n")
    p.edit().putString("answered_reminders", updated).commit()
    return true
  }

  // ---- Home-screen widget options ----
  /** Per-date language: "app" = follow the app language, "ar" = Arabic, "en" = English. */
  fun widgetHijriLang(context: Context): String =
    prefs(context).getString("w_hijri_lang", null) ?: prefs(context).getString("w_date_lang", "app") ?: "app"
  fun widgetGregorianLang(context: Context): String =
    prefs(context).getString("w_greg_lang", null) ?: prefs(context).getString("w_date_lang", "app") ?: "app"
  fun widgetShowHijri(context: Context): Boolean = prefs(context).getBoolean("w_show_hijri", true)
  fun widgetShowGregorian(context: Context): Boolean = prefs(context).getBoolean("w_show_greg", true)
  fun setWidgetOptions(context: Context, hijriLang: String, gregorianLang: String, showHijri: Boolean, showGregorian: Boolean) {
    prefs(context).edit().putString("w_hijri_lang", hijriLang).putString("w_greg_lang", gregorianLang)
      .putBoolean("w_show_hijri", showHijri).putBoolean("w_show_greg", showGregorian).apply()
  }

  /** Widget digits: "en" = 0-9 (default), "ar" = ٠-٩. */
  fun widgetDigits(context: Context): String = prefs(context).getString("w_digits", "en") ?: "en"
  fun setWidgetDigits(context: Context, value: String) { prefs(context).edit().putString("w_digits", value).apply() }
  /** Widget background: "dark" (brand gradient), "glass" (see-through), "blue", "black" (AMOLED). */
  fun lightTheme(context: Context): Boolean = prefs(context).getBoolean("theme_light", false)
  fun setLightTheme(context: Context, v: Boolean) { prefs(context).edit().putBoolean("theme_light", v).apply() }
  fun needsOnboarding(context: Context): Boolean {
    val settings = prefs(context)
    if (settings.getBoolean("onboarded", false)) return false
    if (!settings.getBoolean("onboarding_started", false)) {
      if (settings.contains("loc_lat")) return false // installs predating onboarding
      settings.edit().putBoolean("onboarding_started", true).apply()
    }
    return true
  }
  fun setOnboarded(context: Context) { prefs(context).edit().putBoolean("onboarded", true).apply() }
  /** Widget prayer-name language: "app" / "ar" / "en". */
  fun widgetNamesLang(context: Context): String = prefs(context).getString("w_names", "app") ?: "app"
  fun setWidgetNamesLang(context: Context, v: String) { prefs(context).edit().putString("w_names", v).apply() }
  /** Widget clock: "system" (launcher-drawn, never freezes) or "app" (custom digits). */
  fun widgetClockMode(context: Context): String = prefs(context).getString("w_clock", "system") ?: "system"
  fun setWidgetClockMode(context: Context, v: String) { prefs(context).edit().putString("w_clock", v).apply() }
  fun widgetClockSize(context: Context): String = prefs(context).getString("w_clock_size", "standard")
    ?.takeIf { it in setOf("standard", "large", "extra_large") } ?: "standard"
  fun setWidgetClockSize(context: Context, value: String) {
    prefs(context).edit().putString("w_clock_size", value.takeIf { it in setOf("standard", "large", "extra_large") } ?: "standard").apply()
  }
  fun widgetClockBold(context: Context): Boolean = prefs(context).getBoolean("w_clock_bold", true)
  fun setWidgetClockBold(context: Context, value: Boolean) { prefs(context).edit().putBoolean("w_clock_bold", value).apply() }
  fun widgetClockCentered(context: Context): Boolean = prefs(context).getBoolean("w_clock_centered", false)
  fun setWidgetClockCentered(context: Context, value: Boolean) { prefs(context).edit().putBoolean("w_clock_centered", value).apply() }
  fun widgetShowSunrise(context: Context): Boolean = prefs(context).getBoolean("w_sunrise", false)
  fun setWidgetShowSunrise(context: Context, v: Boolean) { prefs(context).edit().putBoolean("w_sunrise", v).apply() }
  fun widgetStyle(context: Context): String = prefs(context).getString("w_style", "dark") ?: "dark"
  fun setWidgetStyle(context: Context, value: String) { prefs(context).edit().putString("w_style", value).apply() }

  // Compass: user sun-calibration offset (degrees, added to the sensor heading).
  @Volatile private var cachedOffset: Float? = null
  fun compassOffset(ctx: android.content.Context): Float =
    cachedOffset ?: ctx.getSharedPreferences("nur_prayer_settings", android.content.Context.MODE_PRIVATE)
      .getFloat("compass_offset", 0f).also { cachedOffset = it }
  fun setCompassOffset(ctx: android.content.Context, deg: Float) {
    cachedOffset = deg
    ctx.getSharedPreferences("nur_prayer_settings", android.content.Context.MODE_PRIVATE).edit()
      .putFloat("compass_offset", deg).apply()
  }
}
