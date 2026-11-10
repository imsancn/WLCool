package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CapturedPetEntity::class,
        AgentDoctrineEntity::class,
        AutonomousLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class WanlingDatabase : RoomDatabase() {
    abstract fun capturedPetDao(): CapturedPetDao

    companion object {
        @Volatile
        private var INSTANCE: WanlingDatabase? = null

        fun getDatabase(context: Context): WanlingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WanlingDatabase::class.java,
                    "wanling_pu.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
