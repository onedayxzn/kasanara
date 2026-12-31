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
        BillEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        RecurringRuleEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class KasanaraDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun transactionDao(): TransactionDao
    abstract fun billDao(): BillDao
    abstract fun debtDao(): DebtDao
    abstract fun debtPaymentDao(): DebtPaymentDao
    abstract fun recurringRuleDao(): RecurringRuleDao

    companion object {
        @Volatile
        private var INSTANCE: KasanaraDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN interval_count INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE bills ADD COLUMN remind_time TEXT NOT NULL DEFAULT '09:00'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS debts (
                        id TEXT NOT NULL PRIMARY KEY,
                        debt_type TEXT NOT NULL DEFAULT 'payable',
                        person_name TEXT NOT NULL DEFAULT '',
                        title TEXT NOT NULL DEFAULT '',
                        total_amount REAL NOT NULL DEFAULT 0.0,
                        paid_amount REAL NOT NULL DEFAULT 0.0,
                        date TEXT NOT NULL DEFAULT '',
                        due_date TEXT NOT NULL DEFAULT '',
                        wallet TEXT NOT NULL DEFAULT '',
                        affect_wallet INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'unpaid',
                        notes TEXT NOT NULL DEFAULT '',
                        initial_tx_id TEXT,
                        is_deleted INTEGER NOT NULL DEFAULT 0,
                        updated_at TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_debt_type ON debts (debt_type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_status ON debts (status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_due_date ON debts (due_date)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS debt_payments (
                        id TEXT NOT NULL PRIMARY KEY,
                        debt_id TEXT NOT NULL,
                        amount REAL NOT NULL DEFAULT 0.0,
                        date TEXT NOT NULL DEFAULT '',
                        wallet TEXT NOT NULL DEFAULT '',
                        affect_wallet INTEGER NOT NULL DEFAULT 1,
                        notes TEXT NOT NULL DEFAULT '',
                        transaction_id TEXT,
                        is_deleted INTEGER NOT NULL DEFAULT 0,
                        updated_at TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debt_payments_debt_id ON debt_payments (debt_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debt_payments_date ON debt_payments (date)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE debts ADD COLUMN is_installment INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE debts ADD COLUMN installment_frequency TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE debts ADD COLUMN installment_count INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recurring_rules (
                        id TEXT NOT NULL PRIMARY KEY,
                        transaction_type TEXT NOT NULL DEFAULT 'income',
                        amount REAL NOT NULL DEFAULT 0.0,
                        description TEXT NOT NULL DEFAULT '',
                        wallet TEXT NOT NULL DEFAULT '',
                        category TEXT,
                        frequency TEXT NOT NULL DEFAULT 'monthly',
                        next_date TEXT NOT NULL DEFAULT '',
                        is_active INTEGER NOT NULL DEFAULT 1,
                        is_deleted INTEGER NOT NULL DEFAULT 0,
                        updated_at TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_rules_next_date ON recurring_rules (next_date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_rules_is_active ON recurring_rules (is_active)")
            }
        }

        fun getInstance(context: Context): KasanaraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KasanaraDatabase::class.java,
                    "kasanara_native.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { INSTANCE = it }
            }
        }
    }
}
