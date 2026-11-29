package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_logs")
data class PrayerLogEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,
  val dateString: String, // e.g. "2026-09-25"
  val prayerName: String, // "JUMA", "FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"
  val status: String,     // "PRAYED", "NOT_PRAYED"
  val timestamp: Long = System.currentTimeMillis()
)
