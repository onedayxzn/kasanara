package com.kasanara.app.data.repository

import com.kasanara.app.data.db.BillEntity
import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class BudgetProgress(
    val budget: BudgetEntity,
    val categoryName: String,
    val walletName: String,
    val spentAmount: Double,
    val remainingAmount: Double,
    val usagePercentage: Int
)

data class GroupedBudget(
    val categoryId: String,
    val categoryName: String,
    val categoryColor: String,
    val items: List<BudgetProgress>,
    val totalLimit: Double,
    val totalSpent: Double,
    val totalRemaining: Double,
    val totalPercentage: Int,
    val hasGlobal: Boolean,
    val unallocatedSpent: Double,
    val unallocatedWallets: List<String>
)

data class UpcomingBill(
    val bill: BillEntity,
    val daysLeft: Long,
    val urgency: String, // overdue | due_today | due_soon | upcoming
    val categoryName: String,
    val walletName: String
)

data class SplitTransactionAmounts(
    val coveredByTarget: Double,
    val coveredByDonor: Double
)

object DomainCalculations {
    fun recalculateWalletBalances(
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        nowIso: String
    ): List<WalletEntity> {
        val activeTxs = transactions.filter { !it.isDeleted }
        return wallets.map { w ->
            var bal = w.initialBalance
            for (tx in activeTxs) {
                when (tx.transactionType) {
                    "income" -> if (tx.wallet == w.id) bal += tx.amount
                    "expense" -> if (tx.wallet == w.id) bal -= tx.amount
                    "transfer" -> {
                        if (tx.wallet == w.id) bal -= tx.amount
                        if (tx.targetWallet == w.id) bal += tx.amount
                    }
                }
            }
            w.copy(currentBalance = bal, updatedAt = nowIso)
        }
    }

    fun computeBudgetProgress(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        wallets: List<WalletEntity>
    ): List<BudgetProgress> {
        val catMap = categories.associateBy { it.id }
        val walMap = wallets.associateBy { it.id }
        val byId = budgets.associateBy { it.id }
        val spentByBudget = HashMap<String, Double>()

        for (tx in transactions) {
            if (tx.isDeleted || tx.transactionType != "expense") continue
            if (!tx.budget.isNullOrBlank() && byId.containsKey(tx.budget)) {
                val b = byId.getValue(tx.budget)
                val inStart = b.startDate.isBlank() || tx.date >= b.startDate
                val inEnd = b.endDate.isBlank() || tx.date <= b.endDate
                if (inStart && inEnd) {
                    spentByBudget[b.id] = (spentByBudget[b.id] ?: 0.0) + tx.amount
                }
                continue
            }
            for (b in budgets) {
                if (b.startDate.isNotBlank() && tx.date < b.startDate) continue
                if (b.endDate.isNotBlank() && tx.date > b.endDate) continue
                if (!b.wallet.isNullOrBlank() && tx.wallet != b.wallet) continue
                if (tx.category == b.category) {
                    spentByBudget[b.id] = (spentByBudget[b.id] ?: 0.0) + tx.amount
                }
            }
        }

        return budgets.map { b ->
            val spent = spentByBudget[b.id] ?: 0.0
            val limit = b.amountLimit
            val pct = if (limit > 0) min(100, ((spent / limit) * 100.0).roundToInt()) else 0
            BudgetProgress(
                budget = b,
                categoryName = catMap[b.category]?.name ?: "-",
                walletName = if (b.wallet.isNullOrBlank()) "Semua Dompet" else (walMap[b.wallet]?.name ?: "-"),
                spentAmount = spent,
                remainingAmount = limit - spent,
                usagePercentage = pct
            )
        }
    }

    fun computeGroupedBudgets(
        progressList: List<BudgetProgress>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        wallets: List<WalletEntity>
    ): List<GroupedBudget> {
        val catMap = categories.associateBy { it.id }
        val walMap = wallets.associateBy { it.id }
        val grouped = progressList.groupBy { it.budget.category.ifBlank { it.budget.id } }

        return grouped.map { (catId, items) ->
            val globalItems = items.filter { it.budget.wallet.isNullOrBlank() }
            val walletItems = items.filter { !it.budget.wallet.isNullOrBlank() }
            val basis = if (globalItems.isNotEmpty()) globalItems else walletItems

            val totalLimit = basis.sumOf { it.budget.amountLimit }
            val totalSpent = basis.sumOf { it.spentAmount }
            val totalPct = if (totalLimit > 0) min(100, ((totalSpent / totalLimit) * 100.0).roundToInt()) else 0

            var unallocatedSpent = 0.0
            val unallocatedWallets = LinkedHashSet<String>()
            if (globalItems.isEmpty() && walletItems.isNotEmpty()) {
                val allocatedWallets = walletItems.mapNotNull { it.budget.wallet }.toSet()
                val minStart = walletItems.mapNotNull { it.budget.startDate.takeIf(String::isNotBlank) }.minOrNull()
                val maxEnd = walletItems.mapNotNull { it.budget.endDate.takeIf(String::isNotBlank) }.maxOrNull()

                for (tx in transactions) {
                    if (tx.isDeleted || tx.transactionType != "expense") continue
                    if (tx.category != catId) continue
                    if (minStart != null && tx.date < minStart) continue
                    if (maxEnd != null && tx.date > maxEnd) continue
                    if (!tx.budget.isNullOrBlank()) continue
                    if (allocatedWallets.contains(tx.wallet)) continue

                    unallocatedSpent += tx.amount
                    unallocatedWallets.add(walMap[tx.wallet]?.name ?: "Dompet Lain")
                }
            }

            val cat = catMap[catId]
            GroupedBudget(
                categoryId = catId,
                categoryName = cat?.name ?: items.firstOrNull()?.categoryName ?: "-",
                categoryColor = cat?.color ?: "#E85D35",
                items = items,
                totalLimit = totalLimit,
                totalSpent = totalSpent,
                totalRemaining = totalLimit - totalSpent,
                totalPercentage = totalPct,
                hasGlobal = globalItems.isNotEmpty(),
                unallocatedSpent = unallocatedSpent,
                unallocatedWallets = unallocatedWallets.toList()
            )
        }
    }

    fun splitOverBudgetAmount(totalAmount: Double, targetRemaining: Double): SplitTransactionAmounts {
        val available = max(0.0, targetRemaining)
        val coveredByTarget = min(totalAmount, available)
        val coveredByDonor = max(0.0, totalAmount - coveredByTarget)
        return SplitTransactionAmounts(coveredByTarget, coveredByDonor)
    }

    fun advanceDueDate(dueDate: String, frequency: String, intervalCount: Int = 1): String {
        val parsed = runCatching { LocalDate.parse(dueDate) }.getOrNull() ?: return dueDate
        val step = max(1, intervalCount).toLong()
        return when (frequency) {
            "every_n_days" -> parsed.plusDays(step).toString()
            "every_n_weeks" -> parsed.plusWeeks(step).toString()
            "weekly" -> parsed.plusWeeks(1).toString()
            "monthly" -> parsed.plusMonths(1).toString()
            "yearly" -> parsed.plusYears(1).toString()
            else -> dueDate
        }
    }

    fun diffDaysFromToday(dueDate: String, today: LocalDate = LocalDate.now()): Long {
        val parsed = runCatching { LocalDate.parse(dueDate) }.getOrNull() ?: return 999L
        return ChronoUnit.DAYS.between(today, parsed)
    }

    fun buildUpcomingBills(
        bills: List<BillEntity>,
        categories: List<CategoryEntity>,
        wallets: List<WalletEntity>,
        today: LocalDate = LocalDate.now()
    ): List<UpcomingBill> {
        val catMap = categories.associateBy { it.id }
        val walMap = wallets.associateBy { it.id }
        return bills
            .filter { !it.isDeleted && !it.isPaid }
            .map { b ->
                val days = diffDaysFromToday(b.dueDate, today)
                val urgency = when {
                    days < 0 -> "overdue"
                    days == 0L -> "due_today"
                    days <= 3L -> "due_soon"
                    else -> "upcoming"
                }
                UpcomingBill(
                    bill = b,
                    daysLeft = days,
                    urgency = urgency,
                    categoryName = catMap[b.category]?.name ?: "-",
                    walletName = walMap[b.wallet]?.name ?: "-"
                )
            }
            .sortedBy { it.bill.dueDate }
    }
}
