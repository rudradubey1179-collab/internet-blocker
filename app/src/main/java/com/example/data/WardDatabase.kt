package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AppRuleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WardDatabase : RoomDatabase() {
    abstract fun appRuleDao(): AppRuleDao

    companion object {
        private const val DB_NAME = "ward_rules.db"

        @Volatile
        private var instance: WardDatabase? = null

        /**
         * Stored in device-protected storage so BootReceiver and WardVpnService can read
         * per-app firewall rules immediately on LOCKED_BOOT_COMPLETED before first unlock.
         * No secrets or PIN material are stored in this database.
         */
        fun getInstance(context: Context): WardDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): WardDatabase {
            val storageContext = context.applicationContext.createDeviceProtectedStorageContext()
            return Room.databaseBuilder(
                storageContext,
                WardDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
