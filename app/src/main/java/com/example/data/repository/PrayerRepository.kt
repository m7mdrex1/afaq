package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.data.calculator.PrayerTimeCalculator
import com.example.data.calculator.QiblaCalculator
import com.example.data.model.CalculationSettings
import com.example.data.model.DuaItem
import com.example.data.model.IslamicEvent
import com.example.data.model.PrayerSchedule
import com.example.data.model.QiblaInfo
import com.example.data.model.UserLocation
import com.example.data.database.PrayerDatabase
import com.example.data.database.PrayerLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class PrayerRepository(private val context: Context) {

  private val prayerLogDao = PrayerDatabase.getDatabase(context).prayerLogDao()

  private val _selectedLocation = MutableStateFlow(com.example.data.SettingsStore.loadLocation(context))
  val selectedLocation: StateFlow<UserLocation> = _selectedLocation.asStateFlow()

  private val _settings = MutableStateFlow(com.example.data.SettingsStore.loadSettings(context))
  val settings: StateFlow<CalculationSettings> = _settings.asStateFlow()

  fun setLocation(location: UserLocation) {
    _selectedLocation.value = location
    com.example.data.SettingsStore.saveLocation(context, location)
  }

  fun updateSettings(newSettings: CalculationSettings) {
    _settings.value = newSettings
    com.example.data.SettingsStore.saveSettings(context, newSettings)
  }

  suspend fun isJumaPrayed(date: Calendar = Calendar.getInstance()): Boolean = withContext(Dispatchers.IO) {
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date.time)
    val log = prayerLogDao.getJumaLogForDate(dateStr)
    return@withContext log != null && log.status == "PRAYED"
  }

  fun observeJumaPrayed(date: Calendar = Calendar.getInstance()): Flow<Boolean> {
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date.time)
    return prayerLogDao.observeJumaLogForDate(dateStr).map { it != null && it.status == "PRAYED" }
  }

  suspend fun setJumaPrayed(date: Calendar = Calendar.getInstance(), prayed: Boolean) = withContext(Dispatchers.IO) {
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date.time)
    if (prayed) {
      prayerLogDao.insertLog(
        PrayerLogEntity(
          dateString = dateStr,
          prayerName = "JUMA",
          status = "PRAYED",
          timestamp = System.currentTimeMillis()
        )
      )
    } else {
      prayerLogDao.deleteLog(dateStr, "JUMA")
    }
  }

  fun getSchedule(date: Calendar = Calendar.getInstance(), isJumaPrayed: Boolean = false): PrayerSchedule {
    return PrayerTimeCalculator.calculateSchedule(
      location = _selectedLocation.value,
      settings = _settings.value,
      targetDate = date,
      isJumaPrayed = isJumaPrayed
    )
  }

  fun getQibla(deviceHeading: Float, accuracy: Int = 3): QiblaInfo {
    val loc = _selectedLocation.value
    return QiblaCalculator.getQiblaInfo(
      userLat = loc.latitude,
      userLng = loc.longitude,
      deviceHeading = deviceHeading,
      accuracy = accuracy
    )
  }

  @SuppressLint("MissingPermission")
  /** One-shot lookup with a platform fallback for phones without Google Play services. */
  private suspend fun freshLocation(lm: LocationManager?): Location? {
    val googleAvailable = com.google.android.gms.common.GoogleApiAvailability.getInstance()
      .isGooglePlayServicesAvailable(context) == com.google.android.gms.common.ConnectionResult.SUCCESS
    val fused = if (googleAvailable) kotlinx.coroutines.withTimeoutOrNull(8_000) {
      runCatchingLocation {
        kotlinx.coroutines.suspendCancellableCoroutine<Location?> { cont ->
          val cts = com.google.android.gms.tasks.CancellationTokenSource()
          com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { cont.resume(it) { } }
            .addOnFailureListener { cont.resume(null) { } }
          cont.invokeOnCancellation { cts.cancel() }
        }
      }
    } else null
    if (fused != null) return fused
    if (lm == null) return null
    val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { lm.isProviderEnabled(it) } ?: return null
    return kotlinx.coroutines.withTimeoutOrNull(12_000) {
      runCatchingLocation {
        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
          val signal = android.os.CancellationSignal()
          cont.invokeOnCancellation { signal.cancel() }
          LocationManagerCompat.getCurrentLocation(lm, provider, signal, ContextCompat.getMainExecutor(context)) {
            cont.resume(it) { }
          }
        }
      }
    }
  }

  private inline fun runCatchingLocation(lookup: () -> Location?): Location? = try {
    lookup()
  } catch (cancelled: kotlinx.coroutines.CancellationException) {
    throw cancelled
  } catch (_: Exception) {
    null
  }

  @SuppressLint("MissingPermission")
  suspend fun detectGpsLocation(): UserLocation? = withContext(Dispatchers.IO) {
    try {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
      // 1) A FRESH fix (works on a brand-new phone / after reboot, when no "last known" exists).
      var bestLocation: Location? = freshLocation(lm)

      val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
      // 2) Fallback: the best last-known location of any provider.
      if (bestLocation == null) for (provider in providers) {
        if (lm?.isProviderEnabled(provider) == true) {
          val loc = lm.getLastKnownLocation(provider)
          if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
            bestLocation = loc
          }
        }
      }

      if (bestLocation != null) {
        val lat = bestLocation.latitude
        val lng = bestLocation.longitude
        val fallbackName = try { com.example.ramadan.Ramadan.localized(context).getString(com.example.R.string.location_current) } catch (_: Exception) { "Current Location" }
        var cityName = fallbackName
        var countryName = ""

        try {
          val geocoder = Geocoder(context, Locale.getDefault())
          val addresses = geocoder.getFromLocation(lat, lng, 1)
          if (!addresses.isNullOrEmpty()) {
            val addr = addresses[0]
            cityName = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: fallbackName
            countryName = addr.countryName ?: ""
          }
        } catch (_: Exception) {
          // Geocoder network may be unavailable, use coordinates
        }

        val tzId = TimeZone.getDefault().id
        val detected = UserLocation(
          cityName = cityName,
          countryName = countryName,
          latitude = lat,
          longitude = lng,
          isGps = true,
          timeZoneId = tzId
        )
        _selectedLocation.value = detected
        return@withContext detected
      }
    } catch (_: Exception) {
      // Permission or sensor issue
    }
    return@withContext null
  }

  fun getDailyAyah(): Pair<String, String> {
    val ayahs = listOf(
      "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا" to "Indeed, prayer has been decreed upon the believers a decree of specified times. (Surah An-Nisa 4:103)",
      "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ" to "Unquestionably, by the remembrance of Allah hearts are assured. (Surah Ar-Ra'd 13:28)",
      "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ" to "So remember Me; I will remember you. And be grateful to Me and do not deny Me. (Surah Al-Baqarah 2:152)",
      "وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ" to "And seek help through patience and prayer. (Surah Al-Baqarah 2:45)",
      "وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا" to "And whoever fears Allah - He will make for him a way out. (Surah At-Talaq 65:2)"
    )
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return ayahs[dayOfYear % ayahs.size]
  }

  /**
   * أذكار الصباح والمساء والنوم الكاملة مع المصادر في [AdhkarData].
   * بقية الأقسام (أدبار الصلوات، الاستيقاظ، أدعية قرآنية، عامة) من القائمة الأصلية.
   */
  fun getDuas(): List<DuaItem> {
    val legacy = legacyDuas().filter { it.category in setOf("after_prayer", "wake", "quran_dua", "general") }
    return AdhkarData.morning + AdhkarData.evening +
      legacy.filter { it.category == "after_prayer" } + AdhkarData.afterPrayerExtra +
      AdhkarData.sleep + legacy.filter { it.category != "after_prayer" }
  }

  private fun legacyDuas(): List<DuaItem> {
    return listOf(
      // === أذكار الصباح (Morning Adhkar) ===
      DuaItem(
        id = "morning_1",
        category = "morning",
        title = "Morning Gratitude & Tawhid",
        arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
        transliteration = "Asbahna wa-asbahal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la shareeka lah...",
        translation = "We have entered a new day and all dominion belongs to Allah. Praise be to Allah. None has the right to be worshipped except Allah alone.",
        reference = "صحيح مسلم (٢٧٢٣) - Sahih Muslim 2723",
        repeatCount = 1
      ),
      DuaItem(
        id = "morning_2",
        category = "morning",
        title = "Sayyid al-Istighfar",
        arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
        transliteration = "Allahumma anta Rabbi la ilaha illa ant, khalaqtani wa ana 'abduk...",
        translation = "O Allah, You are my Lord, there is none worthy of worship except You. You created me and I am Your slave...",
        reference = "صحيح البخاري (٦٣٠٦) - Sahih al-Bukhari 6306",
        repeatCount = 1
      ),
      DuaItem(
        id = "morning_3",
        category = "morning",
        title = "Affirmation of Faith",
        arabic = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالإِسْلاَمِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
        transliteration = "Radeetu billahi Rabba, wa bil-Islami deena, wa bi-Muhammadin sallallahu 'alayhi wa sallama Nabiyya.",
        translation = "I am pleased with Allah as my Lord, with Islam as my religion, and with Muhammad (pbuh) as my Prophet.",
        reference = "سنن أبي داود (٥٠٧٢) - Sunan Abi Dawud 5072",
        repeatCount = 3
      ),
      DuaItem(
        id = "morning_4",
        category = "morning",
        title = "Invocation for Well-being & Protection",
        arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ العَلِيمُ",
        transliteration = "Bismillahil-ladhi la yadurru ma'as-mihi shay'un fil-ardi wa la fis-sama'i wa Huwas-Sami'ul-'Aleem.",
        translation = "In the Name of Allah, with Whose Name nothing can cause harm in the earth nor in the heavens, and He is the All-Hearing, the All-Knowing.",
        reference = "جامع الترمذي (٣٣٨٨) - Jami` at-Tirmidhi 3388",
        repeatCount = 3
      ),
      DuaItem(
        id = "morning_5",
        category = "morning",
        title = "Tasbih & Tahmid",
        arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ: عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
        transliteration = "Subhanallahi wa bihamdihi: 'adada khalqihi, wa rida nafsihi, wa zinata 'arshihi, wa midada kalimatih.",
        translation = "Glory is to Allah and praise is to Him, by the number of His creation, by His pleasure, by the weight of His Throne, and by the ink of His words.",
        reference = "صحيح مسلم (٢٧٢٦) - Sahih Muslim 2726",
        repeatCount = 3
      ),
      DuaItem(
        id = "morning_6",
        category = "morning",
        title = "Ayat al-Kursi (Morning Protection)",
        arabic = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الأَرْضِ مَن ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالأَرْضَ وَلَا يَؤُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
        transliteration = "Allahu la ilaha illa Huwal-Hayyul-Qayyum...",
        translation = "Whoever recites this when he wakes in the morning will be protected until he reaches the evening.",
        reference = "صحيح الترغيب والترهيب (٦٥٨)، سنن النسائي - An-Nasa'i",
        repeatCount = 1
      ),
      DuaItem(
        id = "morning_7",
        category = "morning",
        title = "Fitrah of Islam",
        arabic = "أَصْبَحْنَا عَلَى فِطْرَةِ الإِسْلاَمِ، وَعَلَى كَلِمَةِ الإِخْلاَصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ",
        transliteration = "Asbahna 'ala fitratil-Islam wa 'ala kalimatil-ikhlas...",
        translation = "We enter the morning upon the natural religion of Islam, the word of sincere faith, and the religion of our Prophet Muhammad.",
        reference = "مسند أحمد (١٥٣٦٠)، صحيح الجامع (٤٦٧٤) - Ahmad",
        repeatCount = 1
      ),

      // === أذكار المساء (Evening Adhkar) ===
      DuaItem(
        id = "evening_1",
        category = "evening",
        title = "Evening Gratitude & Dominion",
        arabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
        transliteration = "Amsayna wa-amsal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la shareeka lah...",
        translation = "We have reached the evening and all dominion belongs to Allah. Praise be to Allah. None has the right to be worshipped except Allah alone.",
        reference = "صحيح مسلم (٢٧٢٣) - Sahih Muslim 2723",
        repeatCount = 1
      ),
      DuaItem(
        id = "evening_2",
        category = "evening",
        title = "Refuge in Allah's Perfect Words",
        arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
        transliteration = "A'oodhu bi-kalimatil-lahit-tammati min sharri ma khalaq.",
        translation = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
        reference = "صحيح مسلم (٢٧٠٩) - Sahih Muslim 2709",
        repeatCount = 3
      ),
      DuaItem(
        id = "evening_3",
        category = "evening",
        title = "Fitrah of Islam",
        arabic = "أَمْسَيْنَا عَلَى فِطْرَةِ الإِسْلاَمِ، وَعَلَى كَلِمَةِ الإِخْلاَصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ",
        transliteration = "Amsayna 'ala fitratil-Islam, wa 'ala kalimatil-ikhlas, wa 'ala deeni Nabiyyina Muhammadin (pbuh)...",
        translation = "We enter the evening upon the natural religion of Islam, the word of sincere faith, and the religion of our Prophet Muhammad (pbuh).",
        reference = "مسند أحمد (١٥٣٦٠)، صحيح الجامع (٤٦٧٤) - Ahmad 15360",
        repeatCount = 1
      ),
      DuaItem(
        id = "evening_4",
        category = "evening",
        title = "Sufficiency of Allah",
        arabic = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
        transliteration = "Hasbiyallahu la ilaha illa Huwa 'alayhi tawakkaltu wa Huwa Rabbul-'Arshil-'Azeem.",
        translation = "Allah is sufficient for me. There is none worthy of worship except Him. In Him I put my trust, and He is the Lord of the Mighty Throne.",
        reference = "سنن أبي داود (٥٠٨١) - Sunan Abi Dawud 5081",
        repeatCount = 7
      ),
      DuaItem(
        id = "evening_5",
        category = "evening",
        title = "Sayyid al-Istighfar in Evening",
        arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
        transliteration = "Allahumma anta Rabbi la ilaha illa ant...",
        translation = "O Allah, You are my Lord, there is none worthy of worship except You.",
        reference = "صحيح البخاري (٦٣٠٦) - Sahih al-Bukhari 6306",
        repeatCount = 1
      ),

      // === أذكار بعد الصلاة (After Prayer) ===
      DuaItem(
        id = "after_prayer_1",
        category = "after_prayer",
        title = "Istighfar and Salam",
        arabic = "أَسْتَغْفِرُ اللَّهَ (٣ مرات)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالإِكْرَامِ",
        transliteration = "Astaghfirullah (3x). Allahumma Antas-Salamu wa minkas-salam, tabarakta ya Dhal-Jalali wal-Ikram.",
        translation = "I ask Allah for forgiveness (3x). O Allah, You are Peace and from You comes peace. Blessed are You, O Owner of Majesty and Honor.",
        reference = "صحيح مسلم (٥٩١) - Sahih Muslim 591",
        repeatCount = 1
      ),
      DuaItem(
        id = "after_prayer_2",
        category = "after_prayer",
        title = "Tawhid After Salah",
        arabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ",
        transliteration = "La ilaha illallahu wahdahu la shareeka lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in qadeer...",
        translation = "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and praise. O Allah, none can withhold what You have given...",
        reference = "صحيح البخاري (٨٤٤)، صحيح مسلم (٥٩٣) - Bukhari 844",
        repeatCount = 1
      ),
      DuaItem(
        id = "after_prayer_3",
        category = "after_prayer",
        title = "The 33 Tasbih, Tahmid, Takbir",
        arabic = "سُبْحَانَ اللَّهِ (٣٣)، الْحَمْدُ لِلَّهِ (٣٣)، اللَّهُ أَكْبَرُ (٣٣)، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
        transliteration = "SubhanAllah (33x), Alhamdulillah (33x), Allahu Akbar (33x)...",
        translation = "Glory be to Allah (33x), Praise be to Allah (33x), Allah is the Greatest (33x), completed with: None has the right to be worshipped except Allah alone.",
        reference = "صحيح مسلم (٥٩٧) - Sahih Muslim 597",
        repeatCount = 1
      ),
      DuaItem(
        id = "after_prayer_4",
        category = "after_prayer",
        title = "Ayat al-Kursi After Salah",
        arabic = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الأَرْضِ... وَهُوَ الْعَلِيُّ الْعَظِيمُ",
        transliteration = "Allahu la ilaha illa Huwal-Hayyul-Qayyum...",
        translation = "Whoever recites Ayat al-Kursi after every obligatory prayer, nothing prevents him from entering Paradise except death.",
        reference = "صحيح الجامع (٦٤٦٤)، السنن الكبرى للنسائي - An-Nasa'i (Sahih)",
        repeatCount = 1
      ),
      DuaItem(
        id = "after_prayer_5",
        category = "after_prayer",
        title = "Asking Help for Worship",
        arabic = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
        transliteration = "Allahumma a'innee 'ala dhikrika wa shukrika wa husni 'ibadatik.",
        translation = "O Allah, help me to remember You, thank You, and worship You in the best manner.",
        reference = "سنن أبي داود (١٥٢٢) - Sunan Abi Dawud 1522 (Sahih)",
        repeatCount = 1
      ),

      // === أذكار النوم (Sleep Adhkar) ===
      DuaItem(
        id = "sleep_1",
        category = "sleep",
        title = "Placing One's Side Down",
        arabic = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي وَبِكَ أَرْفَعُهُ، إِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ",
        transliteration = "Bismika Rabbi wada'tu janbi wa bika arfa'uh, in amsakta nafsi farhamha, wa in arsaltaha fahfadhha...",
        translation = "In Your Name my Lord, I put my side down and by You I raise it up. If You take my soul have mercy upon it, and if You send it back protect it as You protect Your righteous slaves.",
        reference = "صحيح البخاري (٦٣٢٠)، صحيح مسلم (٢٧١٤) - Bukhari 6320",
        repeatCount = 1
      ),
      DuaItem(
        id = "sleep_2",
        category = "sleep",
        title = "In Your Name I Die and Live",
        arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
        transliteration = "Bismika Allahumma amootu wa-ahya.",
        translation = "In Your Name, O Allah, I die and I live.",
        reference = "صحيح البخاري (٦٣٢٤) - Sahih al-Bukhari 6324",
        repeatCount = 1
      ),
      DuaItem(
        id = "sleep_3",
        category = "sleep",
        title = "Protection on the Day of Resurrection",
        arabic = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
        transliteration = "Allahumma qinee 'adhabaka yawma tab'athu 'ibadak.",
        translation = "O Allah, protect me from Your punishment on the Day You resurrect Your servants.",
        reference = "سنن أبي داود (٥٠٤٥)، جامع الترمذي (٣٣٩٨) - Abu Dawud 5045",
        repeatCount = 3
      ),
      DuaItem(
        id = "sleep_4",
        category = "sleep",
        title = "Ayat al-Kursi Before Sleeping",
        arabic = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ... وَلَا يَؤُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
        transliteration = "Allahu la ilaha illa Huwal-Hayyul-Qayyum...",
        translation = "Recite Ayat al-Kursi when going to bed; an angel will protect you and no devil will approach you until morning.",
        reference = "صحيح البخاري (٢٣١١) - Sahih al-Bukhari 2311",
        repeatCount = 1
      ),

      // === أذكار الاستيقاظ (Waking Adhkar) ===
      DuaItem(
        id = "wake_1",
        category = "wake",
        title = "Praise Upon Waking",
        arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
        transliteration = "Alhamdu lillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushoor.",
        translation = "Praise be to Allah Who brought us back to life after causing us to die, and unto Him is the resurrection.",
        reference = "صحيح البخاري (٦٣١٢)، صحيح مسلم (٢٧١١) - Bukhari 6312",
        repeatCount = 1
      ),
      DuaItem(
        id = "wake_2",
        category = "wake",
        title = "Restoration of Health and Remembrance",
        arabic = "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ",
        transliteration = "Alhamdu lillahil-ladhi 'afani fee jasadi, wa radda 'alayya roohee, wa adhina lee bidhikrih.",
        translation = "Praise be to Allah Who gave me good health in my body, returned to me my soul, and permitted me to remember Him.",
        reference = "جامع الترمذي (٣٤٠١) - Jami` at-Tirmidhi 3401 (Hasan)",
        repeatCount = 1
      ),
      DuaItem(
        id = "wake_3",
        category = "wake",
        title = "Tawhid Upon Turning at Night or Waking",
        arabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        transliteration = "La ilaha illallahu wahdahu la shareeka lah... SubhanAllah wal-hamdulillah...",
        translation = "Whoever wakes and says this, then asks Allah for forgiveness or makes supplication, his prayer will be answered.",
        reference = "صحيح البخاري (١١٥٤) - Sahih al-Bukhari 1154",
        repeatCount = 1
      ),

      // === أدعية من القرآن الكريم (Quranic Supplications) ===
      DuaItem(
        id = "quran_1",
        category = "quran_dua",
        title = "Goodness in Both Worlds",
        arabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
        transliteration = "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar.",
        translation = "Our Lord, give us in this world that which is good and in the Hereafter that which is good, and save us from the punishment of the Fire.",
        reference = "سورة البقرة: ٢٠١ (Surah Al-Baqarah 2:201)",
        repeatCount = 1
      ),
      DuaItem(
        id = "quran_2",
        category = "quran_dua",
        title = "Dua for Parents",
        arabic = "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
        transliteration = "Rabbi irhamhuma kama rabbayani sagheera.",
        translation = "My Lord, have mercy upon them as they brought me up when I was small.",
        reference = "سورة الإسراء: ٢٤ (Surah Al-Isra 17:24)",
        repeatCount = 1
      ),
      DuaItem(
        id = "quran_3",
        category = "quran_dua",
        title = "Dua for Firmness of Heart",
        arabic = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً إِنَّكَ أَنتَ الْوَهَّابُ",
        transliteration = "Rabbana la tuzigh quloobana ba'da idh hadaytana wa hab lana min ladunka rahmah...",
        translation = "Our Lord, let not our hearts deviate after You have guided us and grant us from Yourself mercy. Indeed, You are the Bestower.",
        reference = "سورة آل عمران: ٨ (Surah Ali 'Imran 3:8)",
        repeatCount = 1
      ),
      DuaItem(
        id = "quran_4",
        category = "quran_dua",
        title = "Dua of Yunus in Distress",
        arabic = "لَّا إِلَهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ",
        transliteration = "La ilaha illa Anta subhanaka innee kuntu minaz-zalimeen.",
        translation = "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.",
        reference = "سورة الأنبياء: ٨٧ (Surah Al-Anbiya 21:87)",
        repeatCount = 1
      ),
      DuaItem(
        id = "quran_5",
        category = "quran_dua",
        title = "Dua for Forgiveness and Steadfastness",
        arabic = "رَبَّنَا اغْفِرْ لَنَا ذُنُوبَنَا وَإِسْرَافَنَا فِي أَمْرِنَا وَثَبِّتْ أَقْدَامَنَا وَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ",
        transliteration = "Rabbanaghfir lana dhunoobana wa israfana fee amrina wa thabbit aqdamana...",
        translation = "Our Lord, forgive us our sins and the excess in our affairs and plant firmly our feet and give us victory over the disbelieving people.",
        reference = "سورة آل عمران: ١٤٧ (Surah Ali 'Imran 3:147)",
        repeatCount = 1
      ),

      // === أذكار وأدعية عامة (General Adhkar) ===
      DuaItem(
        id = "general_1",
        category = "general",
        title = "Treasure of Paradise",
        arabic = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        transliteration = "La hawla wa la quwwata illa billah.",
        translation = "There is no power nor might except with Allah. (A treasure from the treasures of Paradise).",
        reference = "صحيح البخاري (٤٢٠٥)، صحيح مسلم (٢٧٠٤) - Bukhari 4205",
        repeatCount = 10
      ),
      DuaItem(
        id = "general_2",
        category = "general",
        title = "Light on Tongue, Heavy on Scale",
        arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
        transliteration = "Subhanallahi wa bihamdihi, Subhanallahil-'Azeem.",
        translation = "Glory be to Allah and His is the praise, Glory be to Allah the Supreme. (Beloved to the Most Merciful).",
        reference = "صحيح البخاري (٦٤٠٦)، صحيح مسلم (٢٦٩٤) - Bukhari 6406",
        repeatCount = 10
      ),
      DuaItem(
        id = "general_3",
        category = "general",
        title = "Asking for Beneficial Knowledge and Sustenance",
        arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
        transliteration = "Allahumma innee as'aluka 'ilman nafi'an, wa rizqan tayyiban, wa 'amalan mutaqabbala.",
        translation = "O Allah, I ask You for beneficial knowledge, good and lawful provision, and accepted deeds.",
        reference = "سنن ابن ماجه (٩٢٥) - Sunan Ibn Majah 925 (Sahih)",
        repeatCount = 1
      ),
      DuaItem(
        id = "general_4",
        category = "general",
        title = "Seeking Forgiveness and Repentance",
        arabic = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ",
        transliteration = "Astaghfirullahal-'Azeem alladhi la ilaha illa Huwal-Hayyul-Qayyoomu wa atoobu ilayh.",
        translation = "Whoever says this, his sins will be forgiven even if he fled from battle.",
        reference = "سنن أبي داود (١٥١٧)، جامع الترمذي (٣٥٧٧) - Abu Dawud 1517",
        repeatCount = 3
      ),
      DuaItem(
        id = "general_5",
        category = "general",
        title = "Blessings Upon the Prophet",
        arabic = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
        transliteration = "Allahumma salli 'ala Muhammadin wa 'ala aali Muhammad...",
        translation = "Whoever sends blessings upon me once, Allah will send blessings upon him tenfold.",
        reference = "صحيح البخاري (٣٣٧٠)، صحيح مسلم (٤٠٦) - Sahih al-Bukhari 3370",
        repeatCount = 10
      )
    )
  }

  fun getIslamicEvents(): List<IslamicEvent> {
    return listOf(
      IslamicEvent("Islamic New Year", "رأس السنة الهجرية", 1, "Muharram", 1, "Beginning of the Hijri calendar year."),
      IslamicEvent("Day of Ashura", "يوم عاشوراء", 10, "Muharram", 1, "Commemoration of the deliverance of Moses and Bani Israel."),
      IslamicEvent("Mawlid an-Nabi", "المولد النبوي", 12, "Rabi' al-Awwal", 3, "Birth of Prophet Muhammad (peace be upon him)."),
      IslamicEvent("Isra and Mi'raj", "الإسراء والمعراج", 27, "Rajab", 7, "Night journey and ascension of the Prophet."),
      IslamicEvent("Start of Ramadan", "بداية شهر رمضان", 1, "Ramadan", 9, "First day of the holy month of fasting."),
      IslamicEvent("Laylat al-Qadr", "ليلة القدر", 27, "Ramadan", 9, "The Night of Power, better than a thousand months."),
      IslamicEvent("Eid al-Fitr", "عيد الفطر المبارك", 1, "Shawwal", 10, "Festival marking the end of Ramadan."),
      IslamicEvent("Day of Arafah", "يوم عرفة", 9, "Dhu al-Hijjah", 12, "The climax of the Hajj pilgrimage in Makkah."),
      IslamicEvent("Eid al-Adha", "عيد الأضحى المبارك", 10, "Dhu al-Hijjah", 12, "Festival of the Sacrifice following Hajj.")
    )
  }
}
