package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CapturedPetEntity::class,
        AgentDoctrineEntity::class,
        AutonomousLogEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class WanlingDatabase : RoomDatabase() {
    abstract fun capturedPetDao(): CapturedPetDao

    companion object {
        @Volatile
        private var INSTANCE: WanlingDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `agent_doctrines` (
                        `spiritId` TEXT NOT NULL,
                        `generation` INTEGER NOT NULL,
                        `eloRating` INTEGER NOT NULL,
                        `wins` INTEGER NOT NULL,
                        `losses` INTEGER NOT NULL,
                        `doctrineTitle` TEXT NOT NULL,
                        `preferredRange` REAL NOT NULL,
                        `kitingTendency` REAL NOT NULL,
                        `dodgeSensitivity` REAL NOT NULL,
                        `skillBurstBias` REAL NOT NULL,
                        `flankAngleBias` REAL NOT NULL,
                        `survivalPriority` REAL NOT NULL,
                        `lastEvolutionSummary` TEXT NOT NULL,
                        `doctrineCodeSnippet` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`spiritId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `autonomous_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `detail` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `captured_pets` ADD COLUMN `expeditionDurationSeconds` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_captured_pets_spiritId` ON `captured_pets` (`spiritId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_captured_pets_formationSlot` ON `captured_pets` (`formationSlot`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_captured_pets_isFavorite` ON `captured_pets` (`isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_autonomous_logs_timestamp` ON `autonomous_logs` (`timestamp`)")
            }
        }

        fun getDatabase(context: Context): WanlingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WanlingDatabase::class.java,
                    "wanling_pu.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
