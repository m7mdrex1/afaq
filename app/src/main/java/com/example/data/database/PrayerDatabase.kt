package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PrayerLogEntity::class], version = 1, exportSchema = false)
abstract class PrayerDatabase : RoomDatabase() {
  abstract fun prayerLogDao(): PrayerLogDao

  companion object {
    @Volatile
    private var INSTANCE: PrayerDatabase? = null

    fun getDatabase(context: Context): PrayerDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          PrayerDatabase::class.java,
          "nur_prayer_db"
        ).fallbackToDestructiveMigration().build()
        INSTANCE = instance
        instance
      }
    }
  }
}
