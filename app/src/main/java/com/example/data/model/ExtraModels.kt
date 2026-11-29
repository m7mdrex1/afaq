package com.example.data.model

data class DuaItem(
  val id: String,
  val category: String,
  val title: String,
  val arabic: String,
  val transliteration: String,
  val translation: String,
  val reference: String,
  val repeatCount: Int = 1
)

data class DhikrItem(
  val id: String,
  val arabic: String,
  val transliteration: String,
  val translation: String,
  val targetCount: Int = 33,
  val currentCount: Int = 0
)

data class IslamicEvent(
  val name: String,
  val arabicName: String,
  val hijriDay: Int,
  val hijriMonthName: String,
  val hijriMonthIndex: Int, // 1-12
  val description: String
)
