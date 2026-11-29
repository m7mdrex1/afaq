package com.example.data.model

enum class SunnahCategory(val titleAr: String, val titleEn: String) {
  ALL("الكل", "All"),
  PRAYER("الصلاة والسنن الرواتب", "Prayer & Rawatib"),
  DAILY("الحياة اليومية", "Daily Habits"),
  PURIFICATION("الطهارة والسواك", "Purification & Siwak"),
  CHARACTER("الأخلاق والتعامل", "Character & Kindness"),
  FOOD("الطعام والشراب", "Food & Drink"),
  SLEEP("النوم والاستيقاظ", "Sleep & Waking"),
  FRIDAY("سنن الجمعة", "Friday Sunnahs"),
  DHIKR_DUA("الأذكار والأدعية", "Adhkar & Supplications"),
  FASTING("الصيام والسنن المستحبة", "Fasting & Voluntary Fasts"),
  CHARITY("الزكاة والصدقة", "Charity & Sadaqah"),
  EATING("آداب الطعام والشراب", "Etiquette of Food & Drink"),
  FAMILY("الأسرة والمجتمع", "Family & Society")
}

data class SunnahItem(
  val id: String,
  val category: SunnahCategory,
  val titleAr: String,
  val titleEn: String,
  val arabicHadith: String,
  val englishTranslation: String,
  val narrator: String,
  val reference: String,
  val rewardAr: String,
  val rewardEn: String,
  val howToApplyAr: String,
  val howToApplyEn: String,
  val isRevivedToday: Boolean = false,
  val narratorAr: String = narrator
)
