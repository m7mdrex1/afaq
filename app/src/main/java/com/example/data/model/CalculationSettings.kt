package com.example.data.model

import com.batoulapps.adhan.CalculationMethod as AdhanMethod
import com.batoulapps.adhan.HighLatitudeRule as AdhanHighLatRule
import com.batoulapps.adhan.Madhab as AdhanMadhab

enum class CalculationMethod(
  val titleAr: String,
  val titleEn: String,
  val adhanMethod: AdhanMethod,
  val descriptionAr: String = "",
  /** Custom angles (adhanMethod = OTHER). ishaInterval > 0 → Isha = Maghrib + minutes. */
  val fajrAngle: Double = 0.0,
  val ishaAngle: Double = 0.0,
  val ishaInterval: Int = 0
) {
  IRAQ_SUNNI(
    "الوقف السني بالعراق",
    "Sunni Endowment Diwan - Iraq",
    AdhanMethod.UMM_AL_QURA,
    "طريقة ديوان الوقف السني الرسمية المعتمدة في بغداد وكافة المحافظات العراقية (احتياط الزوال والغروب)"
  ),
  MAKKAH(
    "جامعة أم القرى - مكة المكرمة",
    "Umm Al-Qura University, Makkah",
    AdhanMethod.UMM_AL_QURA,
    "المعتمدة في المملكة العربية السعودية ودول الخليج العربي"
  ),
  MWL(
    "رابطة العالم الإسلامي (Muslim World League)",
    "Muslim World League",
    AdhanMethod.MUSLIM_WORLD_LEAGUE,
    "معتمدة في أوروبا والشرق الأقصى وأجزاء من العالم الإسلامي (زاوية الفجر ١٨° والعشاء ١٧°)"
  ),
  EGYPT(
    "الهيئة المصرية العامة للمساحة",
    "Egyptian General Authority of Survey",
    AdhanMethod.EGYPTIAN,
    "معتمدة في مصر وشمال إفريقيا وسوريا ولبنان"
  ),
  KARACHI(
    "جامعة العلوم الإسلامية بكراتشي",
    "University of Islamic Sciences, Karachi",
    AdhanMethod.KARACHI,
    "معتمدة في باكستان والهند وبنغلاديش وأفغانستان"
  ),
  DUBAI(
    "دائرة الشؤون الإسلامية - دبي",
    "Dubai / Gulf Region",
    AdhanMethod.DUBAI,
    "معتمدة في دولة الإمارات العربية المتحدة"
  ),
  KUWAIT(
    "وزارة الأوقاف والشؤون الإسلامية - الكويت",
    "Kuwait Ministry of Awqaf",
    AdhanMethod.KUWAIT,
    "معتمدة في دولة الكويت"
  ),
  QATAR(
    "وزارة الأوقاف القطرية",
    "Qatar Ministry of Awqaf",
    AdhanMethod.QATAR,
    "معتمدة في دولة قطر"
  ),
  ISNA(
    "الجمعية الإسلامية لأمريكا الشمالية (ISNA)",
    "Islamic Society of North America (ISNA)",
    AdhanMethod.NORTH_AMERICA,
    "معتمدة في الولايات المتحدة الأمريكية وكندا"
  ),
  SINGAPORE(
    "المجلس الإسلامي لسنغافورة (MUIS)",
    "Majlis Ugama Islam Singapura",
    AdhanMethod.SINGAPORE,
    "معتمدة في سنغافورة وبروناي"
  ),
  MOONSIGHTING(
    "لجنة رؤية الهلال (Moonsighting Committee)",
    "Moonsighting Committee Worldwide",
    AdhanMethod.MOON_SIGHTING_COMMITTEE,
    "معتمدة في بريطانيا وأجزاء من أمريكا الشمالية"
  ),
  TURKEY(
    "رئاسة الشؤون الدينية التركية (Diyanet)",
    "Diyanet İşleri Başkanlığı, Turkey",
    AdhanMethod.OTHER, "معتمدة في تركيا وأذربيجان والبلقان", 18.0, 17.0
  ),
  MALAYSIA(
    "إدارة التنمية الإسلامية الماليزية (JAKIM)",
    "JAKIM, Malaysia",
    AdhanMethod.OTHER, "معتمدة في ماليزيا", 20.0, 18.0
  ),
  INDONESIA(
    "وزارة الشؤون الدينية الإندونيسية (KEMENAG)",
    "Kemenag, Indonesia",
    AdhanMethod.OTHER, "معتمدة في إندونيسيا", 20.0, 18.0
  ),
  MOROCCO(
    "وزارة الأوقاف المغربية",
    "Morocco Ministry of Habous",
    AdhanMethod.OTHER, "معتمدة في المغرب", 19.0, 17.0
  ),
  ALGERIA(
    "وزارة الشؤون الدينية الجزائرية",
    "Algeria Ministry of Religious Affairs",
    AdhanMethod.OTHER, "معتمدة في الجزائر", 18.0, 17.0
  ),
  TUNISIA(
    "وزارة الشؤون الدينية التونسية",
    "Tunisia Ministry of Religious Affairs",
    AdhanMethod.OTHER, "معتمدة في تونس وليبيا", 18.0, 18.0
  ),
  JORDAN(
    "وزارة الأوقاف الأردنية",
    "Jordan Ministry of Awqaf",
    AdhanMethod.OTHER, "معتمدة في الأردن وفلسطين وسوريا ولبنان", 18.0, 18.0
  ),
  FRANCE(
    "اتحاد المنظمات الإسلامية في فرنسا (UOIF 12°)",
    "Union des Organisations Islamiques de France",
    AdhanMethod.OTHER, "معتمدة في فرنسا وبلجيكا", 12.0, 12.0
  ),
  RUSSIA(
    "الإدارة الدينية لمسلمي روسيا",
    "Spiritual Administration of Muslims of Russia",
    AdhanMethod.OTHER, "معتمدة في روسيا وآسيا الوسطى", 16.0, 15.0
  ),
  GULF_OMAN(
    "وزارة الأوقاف العُمانية",
    "Oman Ministry of Awqaf",
    AdhanMethod.OTHER, "معتمدة في سلطنة عُمان واليمن", 18.0, 0.0, 90
  ),
  BAHRAIN(
    "إدارة الأوقاف السنية - البحرين",
    "Bahrain",
    AdhanMethod.OTHER, "معتمدة في البحرين", 19.5, 0.0, 90
  );

  /** Fresh adhan parameters for this method (a new object every call — safe to mutate). */
  fun parameters(): com.batoulapps.adhan.CalculationParameters = when {
    ishaInterval > 0 -> com.batoulapps.adhan.CalculationParameters(fajrAngle, ishaInterval)
    adhanMethod == AdhanMethod.OTHER -> com.batoulapps.adhan.CalculationParameters(fajrAngle, ishaAngle)
    else -> adhanMethod.parameters
  }
}

enum class JuristicMethod(val titleAr: String, val titleEn: String, val adhanMadhab: AdhanMadhab) {
  SHAFI_MALIKI_HANBALI("جمهور الفقهاء (شافعي، مالكي، حنبلي)", "Standard (Shafi'i, Maliki, Hanbali)", AdhanMadhab.SHAFI),
  HANAFI("المذهب الحنفي (عصر متأخر - ظل مثلين)", "Hanafi (Later Asr - 2x shadow)", AdhanMadhab.HANAFI)
}

enum class HighLatitudeRule(val titleAr: String, val titleEn: String, val adhanRule: AdhanHighLatRule) {
  MIDDLE_OF_NIGHT("منتصف الليل (Middle of the Night)", "Middle of the Night", AdhanHighLatRule.MIDDLE_OF_THE_NIGHT),
  SEVENTH_OF_NIGHT("سُبع الليل (Seventh of the Night)", "Seventh of the Night", AdhanHighLatRule.SEVENTH_OF_THE_NIGHT),
  TWILIGHT_ANGLE("زاوية الشفق (Twilight Angle)", "Twilight Angle", AdhanHighLatRule.TWILIGHT_ANGLE)
}

enum class AdhanSound(val titleAr: String, val titleEn: String, val soundType: String) {
  DEFAULT_ADHAN("الأذان الرسمي المعتمد", "Official Adhan", "default_adhan"),
  CUSTOM("صوت مخصص من الهاتف", "Custom Sound File", "custom"),
  SYSTEM_DEFAULT("نغمة الإشعارات الافتراضية", "System Default Tone", "system"),
  SILENT("صامت / اهتزاز فقط", "Vibrate Only", "silent")
}

data class CalculationSettings(
  val method: CalculationMethod = CalculationMethod.IRAQ_SUNNI,
  val juristicMethod: JuristicMethod = JuristicMethod.SHAFI_MALIKI_HANBALI,
  val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
  val adhanSound: AdhanSound = AdhanSound.DEFAULT_ADHAN,
  val customAdhanUri: String? = null,
  val customAdhanName: String? = null,
  val is24HourFormat: Boolean = false,
  val hijriAdjustmentDays: Int = 0,
  // Show English translation toggle (default false for pure clean Arabic)
  val showEnglishTranslation: Boolean = false,
  // 10-min pre-Adhan reminder: "Did you pray the last prayer?"
  val preAdhanReminderEnabled: Boolean = true,
  val followUpReminderEnabled: Boolean = true,
  // Specific offsets in minutes (user fine-tuning)
  val fajrOffsetMinutes: Int = 0,
  val dhuhrOffsetMinutes: Int = 0,
  val asrOffsetMinutes: Int = 0,
  val maghribOffsetMinutes: Int = 0,
  val ishaOffsetMinutes: Int = 0,
  val notificationsEnabled: Map<PrayerType, Boolean> = PrayerType.entries.associateWith { true },
  val jumaReminderEnabled: Boolean = true,
  /** Prayers whose Adhan and Iqama may sound while the phone is on silent or vibrate. */
  val adhanInSilentMode: Set<PrayerAlert> = emptySet(),
  /** true once the user picked the method by hand → never auto-switch it by country again. */
  val methodChosenManually: Boolean = false,
  /** true once the user picked the Asr school by hand. */
  val asrChosenManually: Boolean = false,
  val iqamaEnabled: Boolean = false,
  val iqamaDelays: Map<PrayerAlert, Int> = emptyMap(),
  val prioritizeAlarmTiming: Boolean = false
) {
  fun iqamaDelay(prayer: PrayerAlert): Int =
    (iqamaDelays[prayer] ?: prayer.defaultIqamaMinutes).coerceIn(PrayerAlert.MIN_MINUTES, PrayerAlert.MAX_MINUTES)
}
