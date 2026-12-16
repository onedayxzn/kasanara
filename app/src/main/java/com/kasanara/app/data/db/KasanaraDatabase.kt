package com.kasanara.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WalletEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        TransactionEntity::class,
        BillEntity::class
    ],
    version = 1,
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

        fun getInstance(context: Context): KasanaraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KasanaraDatabase::class.java,
                    "kasanara_native.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
