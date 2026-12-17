package com.kasanara.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WalletEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        TransactionEntity::class,
        BillEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class KasanaraDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun transactionDao(): TransactionDao
    abstract fun billDao(): BillDao

    companion object {
        @Volatile
        private var INSTANCE: KasanaraDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN interval_count INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE bills ADD COLUMN remind_time TEXT NOT NULL DEFAULT '09:00'")
            }
        }

        fun getInstance(context: Context): KasanaraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KasanaraDatabase::class.java,
                    "kasanara_native.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
