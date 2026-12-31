package com.kasanara.app.data.repository

import com.kasanara.app.data.db.BillEntity
import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.DebtEntity
import com.kasanara.app.data.db.DebtPaymentEntity
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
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

data class CategoryDedupPlan(
    val keep: List<CategoryEntity>,
    val duplicateIds: List<String>,
    val remap: Map<String, String>
)

data class MonthlyTrendPoint(
    val label: String,
    val yearMonth: String,
    val income: Double,
    val expense: Double
)

data class DebtItemView(
    val debt: DebtEntity,
    val remainingAmount: Double,
    val progressPercent: Int,
    val walletName: String,
    val daysLeft: Long?,
    val urgency: String, // paid | overdue | due_today | due_soon | upcoming | none
    val payments: List<DebtPaymentEntity>,
    val suggestedInstallmentAmount: Double = 0.0,
    val paidInstallmentCount: Int = 0
)

data class DebtSummary(
    val totalPayableRemaining: Double,
    val totalReceivableRemaining: Double,
    val netDebtPosition: Double, // receivable - payable
    val activePayableCount: Int,
    val activeReceivableCount: Int,
    val overdueCount: Int
)

object DomainCalculations {
    fun recalculateWalletBalances(
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        nowIso: String
    ): List<WalletEntity> {
        val activeTxs = transactions.filter { !it.isDeleted }
        return wallets.map { w ->
            if (w.isDeleted) return@map w
            var bal = w.initialBalance
            for (tx in activeTxs) {
                when (tx.transactionType) {
                    "income", "debt_in" -> if (tx.wallet == w.id) bal += tx.amount
                    "expense", "debt_out" -> if (tx.wallet == w.id) bal -= tx.amount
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
            "biweekly" -> parsed.plusWeeks(2).toString()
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

    fun computeDebtStatus(totalAmount: Double, paidAmount: Double): String {
        val safeTotal = max(0.0, totalAmount)
        val safePaid = max(0.0, paidAmount)
        return when {
            safeTotal > 0.0 && safePaid >= safeTotal - 0.01 -> "paid"
            safePaid > 0.0 -> "partial"
            else -> "unpaid"
        }
    }

    fun computeInstallmentAmount(
        totalAmount: Double,
        remainingAmount: Double,
        installmentCount: Int
    ): Double {
        if (remainingAmount <= 0.0) return 0.0
        if (installmentCount <= 0 || totalAmount <= 0.0) return remainingAmount
        val perInstallment = ceil(totalAmount / installmentCount)
        return min(remainingAmount, perInstallment)
    }

    fun buildDebtViews(
        debts: List<DebtEntity>,
        payments: List<DebtPaymentEntity>,
        wallets: List<WalletEntity>,
        today: LocalDate = LocalDate.now()
    ): List<DebtItemView> {
        val walMap = wallets.associateBy { it.id }
        val paymentsByDebt = payments.filter { !it.isDeleted }.groupBy { it.debtId }
        return debts
            .filter { !it.isDeleted }
            .map { d ->
                val list = paymentsByDebt[d.id].orEmpty().sortedWith(
                    compareByDescending<DebtPaymentEntity> { it.date }.thenByDescending { it.updatedAt }
                )
                val remaining = max(0.0, d.totalAmount - d.paidAmount)
                val pct = if (d.totalAmount > 0) min(100, ((d.paidAmount / d.totalAmount) * 100.0).roundToInt()) else 0
                val status = computeDebtStatus(d.totalAmount, d.paidAmount)
                val daysLeft = if (d.dueDate.isNotBlank() && status != "paid") {
                    diffDaysFromToday(d.dueDate, today).takeIf { it != 999L }
                } else {
                    null
                }
                val urgency = when {
                    status == "paid" -> "paid"
                    daysLeft == null -> "none"
                    daysLeft < 0L -> "overdue"
                    daysLeft == 0L -> "due_today"
                    daysLeft <= 7L -> "due_soon"
                    else -> "upcoming"
                }
                val suggestedInstallment = if (d.isInstallment && status != "paid") {
                    computeInstallmentAmount(d.totalAmount, remaining, d.installmentCount)
                } else {
                    remaining
                }
                DebtItemView(
                    debt = d.copy(status = status),
                    remainingAmount = remaining,
                    progressPercent = pct,
                    walletName = walMap[d.wallet]?.name ?: "-",
                    daysLeft = daysLeft,
                    urgency = urgency,
                    payments = list,
                    suggestedInstallmentAmount = suggestedInstallment,
                    paidInstallmentCount = list.size
                )
            }
    }

    fun computeDebtSummary(
        debts: List<DebtEntity>,
        today: LocalDate = LocalDate.now()
    ): DebtSummary {
        var payableRem = 0.0
        var receivableRem = 0.0
        var activePayable = 0
        var activeReceivable = 0
        var overdue = 0
        for (d in debts) {
            if (d.isDeleted) continue
            val status = computeDebtStatus(d.totalAmount, d.paidAmount)
            val rem = max(0.0, d.totalAmount - d.paidAmount)
            if (status == "paid" || rem <= 0.01) continue
            if (d.debtType == "receivable") {
                receivableRem += rem
                activeReceivable++
            } else {
                payableRem += rem
                activePayable++
            }
            if (d.dueDate.isNotBlank()) {
                val days = diffDaysFromToday(d.dueDate, today)
                if (days < 0L && days != 999L) overdue++
            }
        }
        return DebtSummary(
            totalPayableRemaining = payableRem,
            totalReceivableRemaining = receivableRem,
            netDebtPosition = receivableRem - payableRem,
            activePayableCount = activePayable,
            activeReceivableCount = activeReceivable,
            overdueCount = overdue
        )
    }

    fun categoryDedupKey(name: String, categoryType: String): String =
        "${name.trim().lowercase()}|${categoryType.trim().lowercase()}"

    fun planCategoryDeduplication(
        categories: List<CategoryEntity>,
        usageCounts: Map<String, Int> = emptyMap()
    ): CategoryDedupPlan {
        val active = categories.filter { !it.isDeleted }
        val grouped = active.groupBy { categoryDedupKey(it.name, it.categoryType) }
        val keep = ArrayList<CategoryEntity>(grouped.size)
        val duplicateIds = ArrayList<String>()
        val remap = LinkedHashMap<String, String>()

        for (group in grouped.values) {
            if (group.size == 1) {
                keep.add(group[0])
                continue
            }
            val canonical = group.sortedWith(
                compareByDescending<CategoryEntity> { usageCounts[it.id] ?: 0 }
                    .thenByDescending { it.id.startsWith("default-") }
                    .thenBy { it.updatedAt }
                    .thenBy { it.id }
            ).first()
            keep.add(canonical)
            for (c in group) {
                if (c.id != canonical.id) {
                    duplicateIds.add(c.id)
                    remap[c.id] = canonical.id
                }
            }
        }
        return CategoryDedupPlan(keep = keep, duplicateIds = duplicateIds, remap = remap)
    }

    fun renewBudgetDates(
        startDate: String,
        endDate: String,
        period: String,
        today: LocalDate = LocalDate.now()
    ): Pair<String, String> {
        val baseStart = runCatching { LocalDate.parse(startDate) }.getOrElse { today.withDayOfMonth(1) }
        val baseEnd = runCatching { LocalDate.parse(endDate) }.getOrElse { baseStart.withDayOfMonth(baseStart.lengthOfMonth()) }
        return when (period) {
            "weekly" -> {
                val nextStart = baseEnd.plusDays(1)
                nextStart.toString() to nextStart.plusDays(6).toString()
            }
            "yearly" -> {
                val nextStart = baseStart.plusYears(1)
                val nextEnd = baseEnd.plusYears(1)
                nextStart.toString() to nextEnd.toString()
            }
            else -> {
                val nextMonth = baseStart.plusMonths(1)
                val nextStart = if (baseStart.dayOfMonth == 1) nextMonth.withDayOfMonth(1) else baseEnd.plusDays(1)
                val nextEnd = if (baseStart.dayOfMonth == 1 && baseEnd.dayOfMonth == baseEnd.lengthOfMonth()) {
                    nextStart.withDayOfMonth(nextStart.lengthOfMonth())
                } else {
                    val spanDays = max(0L, ChronoUnit.DAYS.between(baseStart, baseEnd))
                    nextStart.plusDays(spanDays)
                }
                nextStart.toString() to nextEnd.toString()
            }
        }
    }

    fun computeMonthlyTrend(
        transactions: List<TransactionEntity>,
        monthsCount: Int = 6,
        today: LocalDate = LocalDate.now()
    ): List<MonthlyTrendPoint> {
        val count = monthsCount.coerceAtLeast(1)
        val monthFmt = java.time.format.DateTimeFormatter.ofPattern("MMM", java.util.Locale("id", "ID"))
        val ymFmt = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")
        val months = (count - 1 downTo 0).map { offset ->
            today.withDayOfMonth(1).minusMonths(offset.toLong())
        }
        val incomeMap = HashMap<String, Double>()
        val expenseMap = HashMap<String, Double>()
        for (tx in transactions) {
            if (tx.isDeleted || tx.date.length < 7) continue
            val ym = tx.date.substring(0, 7)
            when (tx.transactionType) {
                "income" -> incomeMap[ym] = (incomeMap[ym] ?: 0.0) + tx.amount
                "expense" -> expenseMap[ym] = (expenseMap[ym] ?: 0.0) + tx.amount
            }
        }
        return months.map { d ->
            val ym = d.format(ymFmt)
            MonthlyTrendPoint(
                label = d.format(monthFmt),
                yearMonth = ym,
                income = incomeMap[ym] ?: 0.0,
                expense = expenseMap[ym] ?: 0.0
            )
        }
    }
}
