package dev.frakw.ftmsbridge.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.frakw.ftmsbridge.retention.TrainingRetentionManager

@Database(entities = [WorkoutEntity::class, SampleEntity::class, JourneyEntity::class], version = 9, exportSchema = false)
abstract class BridgeDatabase : RoomDatabase() {
    abstract fun workouts(): WorkoutDao

    companion object {
        fun create(context: Context): BridgeDatabase = Room
            .databaseBuilder(
                context.applicationContext,
                BridgeDatabase::class.java,
                TrainingRetentionManager.DATABASE_NAME,
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9).build()

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN targetDurationSeconds INTEGER")
                db.execSQL("ALTER TABLE workouts ADD COLUMN targetDistanceMeters REAL")
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN caloriesKcal REAL")
                db.execSQL("ALTER TABLE samples ADD COLUMN sessionDistanceMeters REAL")
                db.execSQL("ALTER TABLE samples ADD COLUMN bikeEnergyKcal INTEGER")
                db.execSQL("ALTER TABLE samples ADD COLUMN sessionEnergyKcal REAL")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE workouts SET synced = 0, syncError = NULL WHERE state = 'COMPLETE'")
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE journey (id INTEGER NOT NULL PRIMARY KEY, distanceMeters REAL NOT NULL, rides INTEGER NOT NULL)")
            }
        }

        /** Exports finished rides again so that they gain the lap Google Health reads the distance from. */
        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE workouts SET synced = 0, syncError = NULL WHERE state = 'COMPLETE'")
            }
        }

        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE samples ADD COLUMN heartRateBpm INTEGER")
            }
        }

        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for (metric in listOf("speed", "cadence", "power", "heartRate")) {
                    db.execSQL("ALTER TABLE workouts ADD COLUMN ${metric}_average REAL")
                    db.execSQL("ALTER TABLE workouts ADD COLUMN ${metric}_maximum REAL")
                }
                db.execSQL(SUMMARIZE_WORKOUTS)
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE workouts SET synced = 0, syncError = NULL WHERE state = 'COMPLETE'")
            }
        }
    }
}
