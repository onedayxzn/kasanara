package com.kasanara.app.data.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    @SerialName("exported_at") val exportedAt: String = "",
    val wallets: List<BackupWallet> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val budgets: List<BackupBudget> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val bills: List<BackupBill> = emptyList(),
    val debts: List<BackupDebt> = emptyList(),
    @SerialName("debt_payments") val debtPayments: List<BackupDebtPayment> = emptyList(),
    @SerialName("recurring_rules") val recurringRules: List<BackupRecurringRule> = emptyList()
)

@Serializable
data class BackupWallet(
    val id: String,
    val name: String,
    @SerialName("wallet_type") val walletType: String = "bank",
    @SerialName("initial_balance") val initialBalance: Double = 0.0,
    @SerialName("current_balance") val currentBalance: Double = 0.0,
    val currency: String = "IDR",
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class BackupCategory(
    val id: String,
    val name: String,
    @SerialName("category_type") val categoryType: String = "expense",
    val color: String = "#E85D35",
    val icon: String = "tag",
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class BackupBudget(
    val id: String,
    val name: String = "",
    val category: String = "",
    val wallet: String? = null,
    @SerialName("amount_limit") val amountLimit: Double = 0.0,
    val period: String = "monthly",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("end_date") val endDate: String = "",
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class BackupTransaction(
    val id: String,
    @SerialName("transaction_type") val transactionType: String = "expense",
    val amount: Double = 0.0,
    val date: String = "",
    val description: String = "",
    val wallet: String = "",
    @SerialName("target_wallet") val targetWallet: String? = null,
    val category: String? = null,
    val budget: String? = null,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class BackupBill(
    val id: String,
    val title: String,
    val amount: Double = 0.0,
    @SerialName("due_date") val dueDate: String = "",
    val frequency: String = "monthly",
    @SerialName("interval_count") val intervalCount: Int = 1,
    @SerialName("remind_days_before") val remindDaysBefore: Int = 1,
    @SerialName("remind_time") val remindTime: String = "09:00",
    val wallet: String = "",
    val category: String = "",
    val notes: String = "",
    @SerialName("is_paid") val isPaid: Boolean = false,
    @SerialName("last_paid_at") val lastPaidAt: String? = null,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class BackupDebt(
    val id: String,
    @SerialName("debt_type") val debtType: String = "payable",
    @SerialName("person_name") val personName: String = "",
    val title: String = "",
    @SerialName("total_amount") val totalAmount: Double = 0.0,
    @SerialName("paid_amount") val paidAmount: Double = 0.0,
    val date: String = "",
    @SerialName("due_date") val dueDate: String = "",
    val wallet: String = "",
    @SerialName("affect_wallet") val affectWallet: Boolean = false,
    val status: String = "unpaid",
    @SerialName("is_installment") val isInstallment: Boolean = false,
    @SerialName("installment_frequency") val installmentFrequency: String = "none",
    @SerialName("installment_count") val installmentCount: Int = 0,
    val notes: String = "",
    @SerialName("initial_tx_id") val initialTxId: String? = null,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class BackupDebtPayment(
    val id: String,
    @SerialName("debt_id") val debtId: String,
    val amount: Double = 0.0,
    val date: String = "",
    val wallet: String = "",
    @SerialName("affect_wallet") val affectWallet: Boolean = true,
    val notes: String = "",
    @SerialName("transaction_id") val transactionId: String? = null,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class BackupRecurringRule(
    val id: String,
    @SerialName("transaction_type") val transactionType: String = "income",
    val amount: Double = 0.0,
    val description: String = "",
    val wallet: String = "",
    val category: String? = null,
    val frequency: String = "monthly",
    @SerialName("next_date") val nextDate: String = "",
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = ""
)
