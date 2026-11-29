package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CalculationSettings
import com.example.data.model.DhikrItem
import com.example.data.model.DuaItem
import com.example.data.model.IslamicEvent
import com.example.data.model.PrayerAlert
import com.example.data.model.PrayerSchedule
import com.example.data.model.PrayerType
import com.example.data.model.QiblaInfo
import com.example.data.model.UserLocation
import com.example.data.repository.PrayerRepository
import com.example.data.sensor.CompassSensorManager
import com.example.notification.PrayerAlarmScheduler
import com.example.notification.TakbirAudioPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

/** Pages inside the Settings tab (HOME = the section hub). */
enum class SettingsSection { HOME, TIMES, ADHAN, REMINDERS, QIBLA, ATHKAR, RAMADAN, FASTING, TRAVEL, DISPLAY, WIDGET, WOMEN, ABOUT }

enum class NavTab {
  PRAYER, QIBLA, DUAS, SUNNAH, SETTINGS, TASBIH, CALENDAR
}

data class PrayerUiState(
  val currentTab: NavTab = NavTab.PRAYER,
  val isArabic: Boolean = true, // Arabic language support
  val location: UserLocation = UserLocation.DEFAULT,
  val schedule: PrayerSchedule? = null,
  val selectedDate: Calendar = Calendar.getInstance(),
  val dailyAyah: Pair<String, String> = "" to "",
  val settings: CalculationSettings = CalculationSettings(),
  val womenModeEnabled: Boolean = false,
  val restActive: Boolean = false,
  val restDays: Int = 7,
  val restUntil: Long = 0L,
  // Jum'a Salah
  val isFriday: Boolean = false,
  val isJumaPrayed: Boolean = false,
  // Takbir & Audio
  val isPlayingTakbir: Boolean = false,
  val isBatteryGuideOpen: Boolean = false,
  // Tasbih
  val activeDhikr: DhikrItem = DhikrItem("subhanallah", "سُبْحَانَ اللَّهِ", "SubhanAllah", "Glory be to Allah", 33),
  val tasbihCount: Int = 0,
  val tasbihLap: Int = 0,
  val tasbihTotal: Int = 0,
  val tasbihVibrationEnabled: Boolean = true,
  val isCitySheetOpen: Boolean = false,
  val isSettingsSheetOpen: Boolean = false,
  val settingsSection: SettingsSection = SettingsSection.HOME,
  val isGpsLoading: Boolean = false
)

/**
 * Compass / Qibla state lives in its own flow: it changes up to ~40x per second, and keeping it
 * out of [PrayerUiState] stops every other screen (and the nav bar) from recomposing each tick.
 */
data class CompassUi(
  val qiblaInfo: QiblaInfo = QiblaInfo(bearingToKaaba = 0f, distanceToKaabaKm = 0.0),
  val azimuth: Float = 0f,
  val isSensorAvailable: Boolean = true,
  val isManualMode: Boolean = false,
  val manualHeading: Float = 0f,
  val hasAlignedHapticTriggered: Boolean = false,
  val accuracy: Int = 3,
  /** Sensor session + freshness: the dial snaps (no spin) to the first fresh heading of a session. */
  val session: Int = 0,
  val fresh: Boolean = false,
  /** Sensor heading before the user's sun calibration offset. */
  val rawAzimuth: Float = 0f,
  val disturbed: Boolean = false,
  val errorDegrees: Float = Float.NaN,
  val calibrationOffset: Float = 0f
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = PrayerRepository(application.applicationContext)
  private val compassManager = CompassSensorManager(application.applicationContext)

  private val _uiState = MutableStateFlow(PrayerUiState())
  val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()
  private val _notificationStatus = MutableStateFlow(com.example.notification.NotificationStatus())
  val notificationStatus: StateFlow<com.example.notification.NotificationStatus> = _notificationStatus.asStateFlow()

  // ---- Prayed marks ----
  /** Prayers marked as prayed for the date shown on the prayer screen. */
  private val _prayed = MutableStateFlow<Set<PrayerType>>(emptySet())
  val prayed: StateFlow<Set<PrayerType>> = _prayed.asStateFlow()
  private val _excused = MutableStateFlow<Set<PrayerType>>(emptySet())
  val excused: StateFlow<Set<PrayerType>> = _excused.asStateFlow()
  /** Prayed count of the current PRAYER DAY (resets at Fajr, not midnight). */
  data class PrayedEvent(val type: PrayerType? = null, val id: Int = 0, val count: Int = 0)
  private val _prayedEvent = MutableStateFlow(PrayedEvent())
  /** One event per prayer marked in the app (not the 5th — that one gets the big celebration). */
  val prayedEvent: StateFlow<PrayedEvent> = _prayedEvent.asStateFlow()
  /** Big celebration at most once per date (persisted), whichever way the 5th prayer was marked. */
  private fun maybeCelebrate(dateKey: String) {
    val p = getApplication<Application>().getSharedPreferences("nur_prayer_settings", Context.MODE_PRIVATE)
    if (p.getString("celebrated_day", null) == dateKey) return
    p.edit().putString("celebrated_day", dateKey).apply()
    _celebrate.value = _celebrate.value + 1
  }

  private val _celebrate = MutableStateFlow(0)
  fun consumeCelebration() { _celebrate.value = 0 }
  /** > 0 while a "five prayers done" celebration is waiting to be shown (consumed by the UI). */
  val celebrate: StateFlow<Int> = _celebrate.asStateFlow()
  private val _dayPrayedCount = MutableStateFlow(0)
  val dayPrayedCount: StateFlow<Int> = _dayPrayedCount.asStateFlow()
  private val _dayExcusedCount = MutableStateFlow(0)
  val dayExcusedCount: StateFlow<Int> = _dayExcusedCount.asStateFlow()
  private var prayedJob: kotlinx.coroutines.Job? = null
  private var dayJob: kotlinx.coroutines.Job? = null
  private var scheduleJob: kotlinx.coroutines.Job? = null
  private var observedDateKey: String? = null
  private var observedPrayerDay: String? = null

  private fun displayedDateKey(): String = com.example.notification.PrayerPlanner.dateKey(
    _uiState.value.selectedDate.timeInMillis, com.example.notification.PrayerPlanner.zone(_uiState.value.location)
  )

  private fun observePrayed() {
    val app = getApplication<Application>()
    val date = displayedDateKey()
    if (observedDateKey != date || prayedJob?.isActive != true) {
      observedDateKey = date
      prayedJob?.cancel()
      prayedJob = viewModelScope.launch {
        com.example.data.PrayerTracking.observeMarks(app, date).collect {
          _prayed.value = it.tracked
          _excused.value = it.excused
        }
      }
    }
    val day = com.example.data.PrayerTracking.currentPrayerDayKey(app)
    if (observedPrayerDay == day && dayJob?.isActive == true) return
    observedPrayerDay = day
    dayJob?.cancel()
    dayJob = viewModelScope.launch {
      com.example.data.PrayerTracking.observeMarks(app, day)
        .collect { marks ->
          _dayPrayedCount.value = marks.tracked.count { it.isObligatory }
          _dayExcusedCount.value = marks.excused.size
          // completed from the widget / notification while away → celebrate once when seen
          if (marks.prayed.count { it.isObligatory } >= 5 && !com.example.data.WomenMode.isActive(app)) maybeCelebrate(com.example.data.PrayerTracking.currentPrayerDayKey(app))
        }
    }
  }

  /** App/screen came back to the foreground: refresh times, marks and the prayer-day counter. */
  fun onScreenResumed() = refreshSchedule()

  /** Mark / unmark a prayer (only once its time has come). Syncs widget + notifications. */
  fun togglePrayed(type: PrayerType) {
    if (!type.isObligatory) return
    val prayer = _uiState.value.schedule?.prayers?.firstOrNull { it.type == type } ?: return
    if (prayer.time.timeInMillis > System.currentTimeMillis()) return
    val app = getApplication<Application>()
    val key = displayedDateKey()
    triggerHaptic(longArrayOf(0, 25))
    viewModelScope.launch {
      val nowPrayed = com.example.data.PrayerTracking.toggle(app, type, key)
      if (nowPrayed) com.example.notification.PrayerReminderReceiver.dismissReminderFor(app, type, key)
      if (nowPrayed && type !in com.example.data.WomenMode.excusedOn(app, key)) {
        // the day the user is looking at (today, or a past day in the calendar)
        val doneCount = com.example.data.PrayerTracking.completedOn(app, key).count { it.isObligatory }
        val all5 = doneCount >= 5
        if (all5) maybeCelebrate(key)                              // big celebration
        else _prayedEvent.value = PrayedEvent(type, _prayedEvent.value.id + 1, doneCount) // small "reward" toast
      }
      com.example.widget.AfaqWidget.requestUpdate(app)
      // keep the Jumu'ah flag in sync (Friday Dhuhr is stored as JUMA)
      _uiState.value = _uiState.value.copy(isJumaPrayed = repository.isJumaPrayed(_uiState.value.selectedDate))
    }
  }

  private val _compass = MutableStateFlow(CompassUi())
  val compass: StateFlow<CompassUi> = _compass.asStateFlow()
  private var compassUsers = 0

  val allDuas: List<DuaItem> = repository.getDuas()
  val presetDhikrs: List<DhikrItem> = com.example.data.model.presetDhikrs
  val islamicEvents: List<IslamicEvent> = repository.getIslamicEvents()

  private val vibrator: Vibrator? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      vibratorManager?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
  }

  init {
    val dailyAyah = repository.getDailyAyah()
    _uiState.value = _uiState.value.copy(
      dailyAyah = dailyAyah,
      location = repository.selectedLocation.value,
      settings = repository.settings.value,
      isArabic = com.example.data.SettingsStore.isArabic(application)
    )

    // Compass sensor is started only while the Qibla screen is visible (see startCompass).
    viewModelScope.launch {
      compassManager.compassState.collect { state ->
        var c = _compass.value
        if (c.isManualMode && state.isSensorAvailable && state.fresh) c = c.copy(isManualMode = false)
        val offset = com.example.data.SettingsStore.compassOffset(getApplication())
        val heading = if (c.isManualMode) c.manualHeading else ((state.azimuth + offset) % 360f + 360f) % 360f
        val qibla = repository.getQibla(heading, state.accuracy)
        if (qibla.isAligned && !c.hasAlignedHapticTriggered) {
          triggerHaptic(pattern = longArrayOf(0, 40, 60, 40))
        }
        _compass.value = c.copy(
          azimuth = heading,
          rawAzimuth = state.azimuth,
          disturbed = state.disturbed,
          errorDegrees = state.errorDegrees,
          calibrationOffset = offset,
          accuracy = state.accuracy,
          session = state.session,
          fresh = state.fresh || c.isManualMode,
          isSensorAvailable = state.isSensorAvailable,
          qiblaInfo = qibla,
          hasAlignedHapticTriggered = qibla.isAligned
        )
      }
    }
    updateQibla()

    // Refresh schedule immediately & schedule high-efficiency alarm
    refreshSchedule()
    schedulePrayerAlarm()
  }

  override fun onCleared() {
    super.onCleared()
    compassManager.stop()
    TakbirAudioPlayer.stopTakbir()
  }

  /** Called by the Qibla screen when it appears / disappears — no sensor work elsewhere. */
  fun startCompass() {
    val loc = _uiState.value.location
    compassManager.setLocation(loc.latitude, loc.longitude)
    if (compassUsers++ == 0) compassManager.start()
  }

  /**
   * Sun calibration: the user points the top of the phone at the sun. The sun's true azimuth is
   * computed from time + location, so the difference is this phone's compass bias here.
   * Returns the new offset, or null if the sun is too low / sensor not running.
   */
  fun calibrateWithSun(): Float? {
    val loc = _uiState.value.location
    val sun = com.example.data.sensor.SunPosition.at(System.currentTimeMillis(), loc.latitude, loc.longitude)
    if (sun.altitude < 2.0 || !_compass.value.isSensorAvailable || !_compass.value.fresh) return null
    var off = (sun.azimuth - _compass.value.rawAzimuth).toFloat()
    off = ((off + 540f) % 360f) - 180f
    com.example.data.SettingsStore.setCompassOffset(getApplication(), off)
    triggerHaptic(pattern = longArrayOf(0, 30, 50, 30))
    return off
  }

  fun resetCompassCalibration() {
    com.example.data.SettingsStore.setCompassOffset(getApplication(), 0f)
  }

  fun stopCompass() {
    if (compassUsers > 0 && --compassUsers == 0) compassManager.stop()
  }

  fun setTab(tab: NavTab) {
    val st = _uiState.value
    // Tapping the Settings tab itself always lands on the section hub.
    _uiState.value = if (tab == NavTab.SETTINGS) {
      st.copy(currentTab = tab, settingsSection = SettingsSection.HOME)
    } else st.copy(currentTab = tab)
  }

  /** Context settings button (top bar of each screen) → opens that screen's settings page. */
  fun openSettings(section: SettingsSection) {
    _uiState.value = _uiState.value.copy(currentTab = NavTab.SETTINGS, settingsSection = section, isSettingsSheetOpen = false)
  }

  fun setSelectedDay(day: java.util.Calendar) {
    val c = java.util.Calendar.getInstance()
    c.set(day.get(java.util.Calendar.YEAR), day.get(java.util.Calendar.MONTH), day.get(java.util.Calendar.DAY_OF_MONTH))
    _uiState.value = _uiState.value.copy(selectedDate = c)
    refreshSchedule()
  }

  /** Jump the Mawaqit screen to a specific day (calendar picker), or today with null. */
  fun setSelectedDate(millis: Long?) {
    val c = java.util.Calendar.getInstance()
    if (millis != null) {
      val u = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
      c.set(u.get(java.util.Calendar.YEAR), u.get(java.util.Calendar.MONTH), u.get(java.util.Calendar.DAY_OF_MONTH))
    }
    _uiState.value = _uiState.value.copy(selectedDate = c)
    refreshSchedule()
  }

  fun toggleLanguage() {
    val ar = !_uiState.value.isArabic
    com.example.data.SettingsStore.setArabic(getApplication(), ar)
    _uiState.value = _uiState.value.copy(isArabic = ar)
    com.example.widget.AfaqWidget.requestUpdate(getApplication())
    refreshNotificationStatus()
  }

  fun setLocation(location: UserLocation) {
    repository.setLocation(location)
    // Official method / Asr school / high-latitude rule of the new location's country
    val regional = com.example.data.calculator.RegionalDefaults.apply(_uiState.value.settings, location)
    if (regional != _uiState.value.settings) {
      repository.updateSettings(regional)
      _uiState.value = _uiState.value.copy(settings = regional)
    }
    compassManager.setLocation(location.latitude, location.longitude)
    _uiState.value = _uiState.value.copy(
      location = location,
      isCitySheetOpen = false
    )
    refreshSchedule()
    updateQibla()
    schedulePrayerAlarm()
    try { com.example.travel.Travel.onLocationChanged(getApplication(), location) } catch (_: Exception) { }
  }

  fun toggleCitySheet(open: Boolean) {
    _uiState.value = _uiState.value.copy(isCitySheetOpen = open)
  }

  fun toggleSettingsSheet(open: Boolean) {
    if (open) {
      _uiState.value = _uiState.value.copy(currentTab = NavTab.SETTINGS, isSettingsSheetOpen = false)
    } else {
      _uiState.value = _uiState.value.copy(isSettingsSheetOpen = false)
    }
  }

  fun toggleBatteryGuide(open: Boolean) {
    _uiState.value = _uiState.value.copy(isBatteryGuideOpen = open)
  }

  fun updateSettings(settings: CalculationSettings) {
    saveSettings(settings)
    refreshSchedule()
    schedulePrayerAlarm()
  }

  fun setAdhanInSilentMode(prayer: PrayerAlert, allowed: Boolean) {
    val settings = _uiState.value.settings
    val prayers = settings.adhanInSilentMode
    saveSettings(settings.copy(adhanInSilentMode = if (allowed) prayers + prayer else prayers - prayer))
  }

  private fun saveSettings(settings: CalculationSettings) {
    repository.updateSettings(settings)
    _uiState.value = _uiState.value.copy(settings = settings)
  }

  fun setWomenModeEnabled(enabled: Boolean) = changeWomenMode { com.example.data.WomenMode.setEnabled(getApplication(), enabled) }
  fun setRestDays(days: Int) = changeWomenMode { com.example.data.WomenMode.setDuration(getApplication(), days) }
  fun startRestPeriod() = changeWomenMode { com.example.data.WomenMode.start(getApplication()) }
  fun endRestPeriod() = changeWomenMode { com.example.data.WomenMode.end(getApplication()) }
  private fun changeWomenMode(change: () -> Unit) {
    val wasActive = _uiState.value.restActive
    change()
    refreshSchedule()
    if (wasActive != _uiState.value.restActive) schedulePrayerAlarm()
  }

  fun togglePrayerNotification(prayerType: PrayerType) {
    val currentMap = _uiState.value.settings.notificationsEnabled.toMutableMap()
    val isCurrentlyOn = currentMap[prayerType] ?: true
    currentMap[prayerType] = !isCurrentlyOn
    val updated = _uiState.value.settings.copy(notificationsEnabled = currentMap)
    updateSettings(updated)
  }

  fun testTakbirSound() {
    playSoundPreview(null)
  }

  fun playSoundPreview(customUri: String? = null) {
    if (com.example.data.WomenMode.isActive(getApplication())) return
    if (_uiState.value.isPlayingTakbir) {
      TakbirAudioPlayer.stopTakbir()
      _uiState.value = _uiState.value.copy(isPlayingTakbir = false)
    } else {
      _uiState.value = _uiState.value.copy(isPlayingTakbir = true)
      TakbirAudioPlayer.playSound(getApplication(), customUri) {
        _uiState.value = _uiState.value.copy(isPlayingTakbir = false)
      }
    }
  }

  fun setManualCompassMode(enabled: Boolean) {
    _compass.value = _compass.value.copy(isManualMode = enabled)
    if (!enabled) {
      compassManager.restart()
      val liveHeading = compassManager.compassState.value.azimuth
      val qibla = repository.getQibla(liveHeading, compassManager.compassState.value.accuracy)
      _compass.value = _compass.value.copy(
        azimuth = liveHeading,
        qiblaInfo = qibla,
        hasAlignedHapticTriggered = qibla.isAligned
      )
    }
  }

  /** Optional troubleshooting only: opens the system battery-optimization list. */
  fun requestIgnoreBatteryOptimization() = openSystemScreen(
    com.example.notification.NotificationHealth.batterySettingsIntent()
  )

  init {
    // A rest period can end while this screen stays open; no period notification is needed.
    viewModelScope.launch {
      com.example.data.WomenMode.changes.collect {
        if (_uiState.value.restActive != com.example.data.WomenMode.isActive(getApplication())) {
          refreshSchedule()
          refreshNotificationStatus()
        }
      }
    }
  }

  /** Called when the app/settings screen resumes (user may have changed system settings). */
  fun refreshNotificationStatus() {
    val app = getApplication<Application>()
    if (_uiState.value.restActive != com.example.data.WomenMode.isActive(app)) refreshSchedule()
    val status = com.example.notification.NotificationHealth.read(app)
    if (_notificationStatus.value.exactAlarmsEnabled != status.exactAlarmsEnabled) {
      schedulePrayerAlarm()
    } else {
      _notificationStatus.value = status
    }
  }

  fun openAppSettings() = openSystemScreen(
    com.example.notification.NotificationHealth.appDetailsIntent(getApplication())
  )

  fun openNotificationSettings() = openSystemScreen(
    com.example.notification.NotificationHealth.notificationSettingsIntent(getApplication())
  )

  fun openExactAlarmSettings() = openSystemScreen(
    com.example.notification.NotificationHealth.exactAlarmSettingsIntent(getApplication())
  )

  private fun openSystemScreen(intent: Intent) {
    val context = getApplication<Application>()
    try {
      context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
      try {
        context.startActivity(
          com.example.notification.NotificationHealth.appDetailsIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
      } catch (_: Exception) { }
    }
  }

  fun requestGpsLocation() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isGpsLoading = true)
      val detected = repository.detectGpsLocation()
      _uiState.value = _uiState.value.copy(isGpsLoading = false)
      if (detected != null) {
        setLocation(detected)
      }
    }
  }

  fun changeSelectedDate(daysOffset: Int) {
    val newDate = _uiState.value.selectedDate.clone() as Calendar
    newDate.add(Calendar.DAY_OF_YEAR, daysOffset)
    _uiState.value = _uiState.value.copy(selectedDate = newDate)
    refreshSchedule()
  }

  fun resetDateToToday() {
    _uiState.value = _uiState.value.copy(selectedDate = Calendar.getInstance())
    refreshSchedule()
  }

  fun setManualHeading(heading: Float) {
    val normalized = (heading % 360f + 360f) % 360f
    val qibla = repository.getQibla(normalized)
    if (qibla.isAligned && !_compass.value.hasAlignedHapticTriggered) {
      triggerHaptic(longArrayOf(0, 40, 60, 40))
    }
    _compass.value = _compass.value.copy(
      manualHeading = normalized,
      isManualMode = true,
      azimuth = normalized,
      qiblaInfo = qibla,
      hasAlignedHapticTriggered = qibla.isAligned
    )
  }

  fun toggleManualCompassMode() {
    val newMode = !_compass.value.isManualMode
    _compass.value = _compass.value.copy(isManualMode = newMode)
    if (!newMode) {
      compassManager.restart()
      _compass.value = _compass.value.copy(azimuth = compassManager.compassState.value.azimuth)
      updateQibla()
    }
  }

  // Tasbih functions
  fun selectDhikr(dhikr: DhikrItem) {
    _uiState.value = _uiState.value.copy(
      activeDhikr = dhikr,
      tasbihCount = 0,
      tasbihLap = 0
    )
  }

  fun incrementTasbih() {
    val current = _uiState.value.tasbihCount + 1
    val target = _uiState.value.activeDhikr.targetCount
    val total = _uiState.value.tasbihTotal + 1
    var lap = _uiState.value.tasbihLap

    if (_uiState.value.tasbihVibrationEnabled) {
      if (current >= target) {
        triggerHaptic(longArrayOf(0, 60, 60, 60, 60, 120))
      } else {
        triggerHaptic(longArrayOf(0, 20))
      }
    }

    val newCount = if (current >= target) {
      lap += 1
      0
    } else {
      current
    }

    _uiState.value = _uiState.value.copy(
      tasbihCount = newCount,
      tasbihLap = lap,
      tasbihTotal = total
    )
  }

  fun resetTasbih() {
    _uiState.value = _uiState.value.copy(
      tasbihCount = 0,
      tasbihLap = 0
    )
    triggerHaptic(longArrayOf(0, 40))
  }

  fun toggleTasbihVibration() {
    _uiState.value = _uiState.value.copy(
      tasbihVibrationEnabled = !_uiState.value.tasbihVibrationEnabled
    )
  }

  // Jum'a Salah Methods
  fun logJumaPrayer(prayed: Boolean) {
    viewModelScope.launch {
      repository.setJumaPrayed(_uiState.value.selectedDate, prayed)
      _uiState.value = _uiState.value.copy(isJumaPrayed = prayed)
      refreshSchedule()
      if (prayed) {
        triggerHaptic(longArrayOf(0, 40, 60, 80))
      }
    }
  }

  fun triggerTestJumaNotification() {
    com.example.notification.JumaNotificationReceiver.triggerInteractiveNotificationNow(getApplication())
  }

  fun setMinuteOffsets(fajr: Int, dhuhr: Int, asr: Int, maghrib: Int, isha: Int) {
    val updated = _uiState.value.settings.copy(
      fajrOffsetMinutes = fajr,
      dhuhrOffsetMinutes = dhuhr,
      asrOffsetMinutes = asr,
      maghribOffsetMinutes = maghrib,
      ishaOffsetMinutes = isha
    )
    updateSettings(updated)
  }

  private fun refreshSchedule() {
    val app = getApplication<Application>()
    _uiState.value = _uiState.value.copy(
      womenModeEnabled = com.example.data.WomenMode.enabled(app),
      restActive = com.example.data.WomenMode.isActive(app),
      restDays = com.example.data.WomenMode.durationDays(app),
      restUntil = com.example.data.WomenMode.endMillis(app),
      isPlayingTakbir = if (com.example.data.WomenMode.isActive(app)) false else _uiState.value.isPlayingTakbir
    )
    observePrayed()
    val date = _uiState.value.selectedDate
    scheduleJob?.cancel()
    scheduleJob = viewModelScope.launch {
      val isFriday = date.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
      val isPrayed = isFriday && repository.isJumaPrayed(date)
      val schedule = repository.getSchedule(date, isPrayed)
      _uiState.value = _uiState.value.copy(
        schedule = schedule,
        isFriday = isFriday,
        isJumaPrayed = isPrayed
      )
    }
  }

  private fun updateQibla() {
    val qibla = repository.getQibla(_compass.value.azimuth)
    _compass.value = _compass.value.copy(qiblaInfo = qibla)
  }

  private fun schedulePrayerAlarm() {
    // Reads the persisted city/settings (saved by the repository before this call).
    PrayerAlarmScheduler.rescheduleAll(getApplication())
    _notificationStatus.value = com.example.notification.NotificationHealth.read(getApplication())
  }

  private fun triggerHaptic(pattern: LongArray) {
    try {
      if (vibrator?.hasVibrator() == true) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
          @Suppress("DEPRECATION")
          vibrator?.vibrate(pattern, -1)
        }
      }
    } catch (_: Exception) {
    }
  }
}
