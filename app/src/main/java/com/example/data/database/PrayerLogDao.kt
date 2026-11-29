package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerLogDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: PrayerLogEntity): Long

  @Query("SELECT * FROM prayer_logs WHERE dateString = :dateString")
  fun getLogsForDate(dateString: String): Flow<List<PrayerLogEntity>>

  @Query("SELECT * FROM prayer_logs WHERE dateString = :dateString AND prayerName = 'JUMA' LIMIT 1")
  suspend fun getJumaLogForDate(dateString: String): PrayerLogEntity?

  @Query("SELECT * FROM prayer_logs WHERE dateString = :dateString AND prayerName = 'JUMA' LIMIT 1")
  fun observeJumaLogForDate(dateString: String): Flow<PrayerLogEntity?>

  @Query("SELECT * FROM prayer_logs ORDER BY timestamp DESC")
  fun getAllLogs(): Flow<List<PrayerLogEntity>>

  @Query("DELETE FROM prayer_logs WHERE dateString = :dateString AND prayerName = :prayerName")
  suspend fun deleteLog(dateString: String, prayerName: String)

  @Query("SELECT * FROM prayer_logs WHERE dateString = :dateString")
  suspend fun getLogsForDateOnce(dateString: String): List<PrayerLogEntity>

  @Query("SELECT * FROM prayer_logs WHERE dateString = :dateString AND prayerName = :prayerName ORDER BY timestamp DESC LIMIT 1")
  suspend fun getLog(dateString: String, prayerName: String): PrayerLogEntity?

  @Query("SELECT * FROM prayer_logs WHERE dateString BETWEEN :from AND :to")
  suspend fun getLogsBetween(from: String, to: String): List<PrayerLogEntity>

  /** Replace any existing row(s) for this prayer/date so double taps never create duplicates. */
  @Transaction
  suspend fun upsertStatus(dateString: String, prayerName: String, status: String, timestamp: Long) {
    deleteLog(dateString, prayerName)
    insertLog(PrayerLogEntity(dateString = dateString, prayerName = prayerName, status = status, timestamp = timestamp))
  }
}
