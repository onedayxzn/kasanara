package com.kasanara.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "wallet_type") val walletType: String = "bank",
    @ColumnInfo(name = "initial_balance") val initialBalance: Double = 0.0,
    @ColumnInfo(name = "current_balance") val currentBalance: Double = 0.0,
    val currency: String = "IDR",
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "category_type") val categoryType: String = "expense",
    val color: String = "#E85D35",
    val icon: String = "tag",
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val wallet: String? = null,
    @ColumnInfo(name = "amount_limit") val amountLimit: Double = 0.0,
    val period: String = "monthly",
    @ColumnInfo(name = "start_date") val startDate: String = "",
    @ColumnInfo(name = "end_date") val endDate: String = "",
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["date"]), Index(value = ["wallet"]), Index(value = ["category"])]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "transaction_type") val transactionType: String = "expense",
    val amount: Double = 0.0,
    val date: String = "",
    val description: String = "",
    val wallet: String = "",
    @ColumnInfo(name = "target_wallet") val targetWallet: String? = null,
    val category: String? = null,
    val budget: String? = null,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)

@Entity(
    tableName = "bills",
    indices = [Index(value = ["due_date"]), Index(value = ["is_paid"])]
)
data class BillEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double = 0.0,
    @ColumnInfo(name = "due_date") val dueDate: String = "",
    val frequency: String = "monthly",
    @ColumnInfo(name = "interval_count") val intervalCount: Int = 1,
    @ColumnInfo(name = "remind_days_before") val remindDaysBefore: Int = 1,
    @ColumnInfo(name = "remind_time") val remindTime: String = "09:00",
    val wallet: String = "",
    val category: String = "",
    val notes: String = "",
    @ColumnInfo(name = "is_paid") val isPaid: Boolean = false,
    @ColumnInfo(name = "last_paid_at") val lastPaidAt: String? = null,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)

@Entity(
    tableName = "debts",
    indices = [Index(value = ["debt_type"]), Index(value = ["status"]), Index(value = ["due_date"])]
)
data class DebtEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "debt_type") val debtType: String = "payable", // "payable" (keluar) | "receivable" (masuk/piutang)
    @ColumnInfo(name = "person_name") val personName: String = "",
    val title: String = "",
    @ColumnInfo(name = "total_amount") val totalAmount: Double = 0.0,
    @ColumnInfo(name = "paid_amount") val paidAmount: Double = 0.0,
    val date: String = "",
    @ColumnInfo(name = "due_date") val dueDate: String = "",
    val wallet: String = "",
    @ColumnInfo(name = "affect_wallet") val affectWallet: Boolean = false,
    @ColumnInfo(name = "status") val status: String = "unpaid", // "unpaid" | "partial" | "paid"
    @ColumnInfo(name = "is_installment") val isInstallment: Boolean = false,
    @ColumnInfo(name = "installment_frequency") val installmentFrequency: String = "none", // "none" | "weekly" | "biweekly" | "monthly"
    @ColumnInfo(name = "installment_count") val installmentCount: Int = 0,
    val notes: String = "",
    @ColumnInfo(name = "initial_tx_id") val initialTxId: String? = null,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)

@Entity(
    tableName = "debt_payments",
    indices = [Index(value = ["debt_id"]), Index(value = ["date"])]
)
data class DebtPaymentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "debt_id") val debtId: String,
    val amount: Double = 0.0,
    val date: String = "",
    val wallet: String = "",
    @ColumnInfo(name = "affect_wallet") val affectWallet: Boolean = true,
    val notes: String = "",
    @ColumnInfo(name = "transaction_id") val transactionId: String? = null,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)

@Entity(
    tableName = "recurring_rules",
    indices = [Index(value = ["next_date"]), Index(value = ["is_active"])]
)
data class RecurringRuleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "transaction_type") val transactionType: String = "income",
    val amount: Double = 0.0,
    val description: String = "",
    val wallet: String = "",
    val category: String? = null,
    val frequency: String = "monthly",
    @ColumnInfo(name = "next_date") val nextDate: String = "",
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
)
