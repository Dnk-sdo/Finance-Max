package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppMetaEntity::class,
        MonthEntity::class,
        IncomeEntity::class,
        ExpenseEntity::class,
        ExpenseSubItemEntity::class,
        WaterMeterReadingEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FinLedgerDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: FinLedgerDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_meter_readings` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `year` INTEGER NOT NULL,
                        `monthNumber` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `coldReading` REAL NOT NULL,
                        `hotReading` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): FinLedgerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FinLedgerDatabase::class.java,
                    "finledger_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
