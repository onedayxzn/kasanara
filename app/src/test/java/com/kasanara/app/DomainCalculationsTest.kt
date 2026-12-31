package com.kasanara.app

import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.DebtEntity
import com.kasanara.app.data.db.DebtPaymentEntity
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import com.kasanara.app.data.repository.DomainCalculations
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DomainCalculationsTest {
    @Test
    fun recalculateWalletBalances_handlesIncomeExpenseTransfer() {
        val wallets = listOf(
            WalletEntity(id = "w1", name = "BCA", initialBalance = 1_000_000.0),
            WalletEntity(id = "w2", name = "Cash", initialBalance = 100_000.0)
        )
        val txs = listOf(
            TransactionEntity(id = "t1", transactionType = "income", amount = 500_000.0, wallet = "w1"),
            TransactionEntity(id = "t2", transactionType = "expense", amount = 50_000.0, wallet = "w2"),
            TransactionEntity(id = "t3", transactionType = "transfer", amount = 200_000.0, wallet = "w1", targetWallet = "w2")
        )
        val result = DomainCalculations.recalculateWalletBalances(wallets, txs, "2026-12-16T00:00:00Z")
        assertEquals(1_300_000.0, result[0].currentBalance, 0.01)
        assertEquals(250_000.0, result[1].currentBalance, 0.01)
    }

    @Test
    fun groupedBudgets_tracksMultiWalletAndUnallocatedWarning() {
        val wallets = listOf(
            WalletEntity(id = "blu", name = "bluBCA"),
            WalletEntity(id = "cash", name = "Cash"),
            WalletEntity(id = "cc", name = "Kartu Kredit")
        )
        val cats = listOf(CategoryEntity(id = "jajan", name = "Jajan"))
        val budgets = listOf(
            BudgetEntity(id = "b1", name = "Jajan blu", category = "jajan", wallet = "blu", amountLimit = 20_000.0, startDate = "2026-12-01", endDate = "2026-12-31"),
            BudgetEntity(id = "b2", name = "Jajan Cash", category = "jajan", wallet = "cash", amountLimit = 50_000.0, startDate = "2026-12-01", endDate = "2026-12-31")
        )
        val txs = listOf(
            TransactionEntity(id = "t1", transactionType = "expense", amount = 20_000.0, date = "2026-12-10", wallet = "blu", category = "jajan"),
            TransactionEntity(id = "t2", transactionType = "expense", amount = 15_000.0, date = "2026-12-11", wallet = "cc", category = "jajan")
        )
        val progress = DomainCalculations.computeBudgetProgress(budgets, txs, cats, wallets)
        val grouped = DomainCalculations.computeGroupedBudgets(progress, txs, cats, wallets)

        assertEquals(1, grouped.size)
        assertEquals(70_000.0, grouped[0].totalLimit, 0.01)
        assertEquals(20_000.0, grouped[0].totalSpent, 0.01)
        assertEquals(50_000.0, grouped[0].totalRemaining, 0.01)
        assertEquals(15_000.0, grouped[0].unallocatedSpent, 0.01)
        assertEquals(listOf("Kartu Kredit"), grouped[0].unallocatedWallets)
    }

    @Test
    fun splitOverBudgetAmount_splitsCorrectly() {
        val split = DomainCalculations.splitOverBudgetAmount(30_000.0, 20_000.0)
        assertEquals(20_000.0, split.coveredByTarget, 0.01)
        assertEquals(10_000.0, split.coveredByDonor, 0.01)
    }

    @Test
    fun advanceDueDate_advancesMonthlyWeeklyYearlyAndCustomIntervals() {
        assertEquals("2027-01-15", DomainCalculations.advanceDueDate("2026-12-15", "monthly"))
        assertEquals("2026-12-22", DomainCalculations.advanceDueDate("2026-12-15", "weekly"))
        assertEquals("2027-12-15", DomainCalculations.advanceDueDate("2026-12-15", "yearly"))
        assertEquals("2026-12-15", DomainCalculations.advanceDueDate("2026-12-15", "once"))
        assertEquals("2026-03-04", DomainCalculations.advanceDueDate("2026-01-07", "every_n_weeks", 8))
        assertEquals("2026-03-06", DomainCalculations.advanceDueDate("2026-01-07", "every_n_days", 58))
    }

    @Test
    fun recalculateWalletBalances_handlesDebtInAndDebtOut() {
        val wallets = listOf(WalletEntity(id = "w1", name = "Bank", initialBalance = 500_000.0))
        val txs = listOf(
            TransactionEntity(id = "d1", transactionType = "debt_in", amount = 200_000.0, wallet = "w1"),
            TransactionEntity(id = "d2", transactionType = "debt_out", amount = 150_000.0, wallet = "w1")
        )
        val result = DomainCalculations.recalculateWalletBalances(wallets, txs, "2026-12-26T00:00:00Z")
        assertEquals(550_000.0, result[0].currentBalance, 0.01)
    }

    @Test
    fun debtStatusSummaryAndViews_computeAccurately() {
        val today = LocalDate.of(2026, 12, 26)
        assertEquals("unpaid", DomainCalculations.computeDebtStatus(100_000.0, 0.0))
        assertEquals("partial", DomainCalculations.computeDebtStatus(100_000.0, 40_000.0))
        assertEquals("paid", DomainCalculations.computeDebtStatus(100_000.0, 100_000.0))

        val wallets = listOf(WalletEntity(id = "w1", name = "Bank Nusantara"))
        val debts = listOf(
            DebtEntity(id = "d1", debtType = "payable", personName = "Budi", totalAmount = 500_000.0, paidAmount = 200_000.0, dueDate = "2026-12-20"),
            DebtEntity(id = "d2", debtType = "receivable", personName = "Siti", totalAmount = 300_000.0, paidAmount = 0.0, dueDate = "2026-12-30", wallet = "w1"),
            DebtEntity(id = "d3", debtType = "payable", personName = "Andi", totalAmount = 100_000.0, paidAmount = 100_000.0, dueDate = "2026-12-01")
        )
        val payments = listOf(
            DebtPaymentEntity(id = "p1", debtId = "d1", amount = 200_000.0, date = "2026-12-15")
        )

        val summary = DomainCalculations.computeDebtSummary(debts, today)
        assertEquals(300_000.0, summary.totalPayableRemaining, 0.01)
        assertEquals(300_000.0, summary.totalReceivableRemaining, 0.01)
        assertEquals(0.0, summary.netDebtPosition, 0.01)
        assertEquals(1, summary.activePayableCount)
        assertEquals(1, summary.activeReceivableCount)
        assertEquals(1, summary.overdueCount)

        val views = DomainCalculations.buildDebtViews(debts, payments, wallets, today)
        assertEquals("partial", views[0].debt.status)
        assertEquals("overdue", views[0].urgency)
        assertEquals(-6L, views[0].daysLeft)
        assertEquals(1, views[0].payments.size)
        assertEquals("due_soon", views[1].urgency)
        assertEquals(4L, views[1].daysLeft)
        assertEquals("Bank Nusantara", views[1].walletName)
        assertEquals("paid", views[2].urgency)
    }

    @Test
    fun installmentHelpers_computeBiweeklyAndPerInstallmentAmount() {
        assertEquals("2027-01-09", DomainCalculations.advanceDueDate("2026-12-26", "biweekly"))
        assertEquals(250_000.0, DomainCalculations.computeInstallmentAmount(1_000_000.0, 1_000_000.0, 4), 0.01)
        assertEquals(100_000.0, DomainCalculations.computeInstallmentAmount(1_000_000.0, 100_000.0, 4), 0.01)
        assertEquals(333_334.0, DomainCalculations.computeInstallmentAmount(1_000_000.0, 1_000_000.0, 3), 0.01)
    }

    @Test
    fun planCategoryDeduplication_keepsReferencedOrDeterministicAndRemapsDuplicates() {
        val cats = listOf(
            CategoryEntity(id = "default-makanan", name = "Makanan", categoryType = "expense", updatedAt = "2026-12-01T00:00:00Z"),
            CategoryEntity(id = "uuid-makanan-2", name = " makanan ", categoryType = "expense", updatedAt = "2026-12-02T00:00:00Z"),
            CategoryEntity(id = "uuid-belanja-old", name = "Belanja", categoryType = "expense", updatedAt = "2026-12-01T00:00:00Z"),
            CategoryEntity(id = "default-belanja", name = "Belanja", categoryType = "expense", updatedAt = "2026-12-03T00:00:00Z"),
            CategoryEntity(id = "uuid-bonus-inc", name = "Bonus", categoryType = "income", updatedAt = "2026-12-01T00:00:00Z"),
            CategoryEntity(id = "uuid-bonus-exp", name = "Bonus", categoryType = "expense", updatedAt = "2026-12-01T00:00:00Z")
        )
        val usage = mapOf("uuid-belanja-old" to 3)
        val plan = DomainCalculations.planCategoryDeduplication(cats, usage)

        assertEquals(4, plan.keep.size)
        assertEquals("default-makanan", plan.remap["uuid-makanan-2"])
        assertEquals("uuid-belanja-old", plan.remap["default-belanja"])
        assertEquals(2, plan.duplicateIds.size)
    }

    @Test
    fun recalculateWalletBalances_preservesDeletedWalletsUnchanged() {
        val deletedTime = "2026-12-30T10:00:00Z"
        val wallets = listOf(
            WalletEntity(id = "w1", name = "Active", initialBalance = 100_000.0, updatedAt = "2026-12-01T00:00:00Z"),
            WalletEntity(id = "w2", name = "Deleted", initialBalance = 50_000.0, currentBalance = 50_000.0, isDeleted = true, updatedAt = deletedTime)
        )
        val txs = listOf(
            TransactionEntity(id = "t1", transactionType = "income", amount = 25_000.0, wallet = "w1"),
            TransactionEntity(id = "t2", transactionType = "income", amount = 99_000.0, wallet = "w2")
        )
        val result = DomainCalculations.recalculateWalletBalances(wallets, txs, "2026-12-31T00:00:00Z")
        assertEquals(125_000.0, result[0].currentBalance, 0.01)
        assertEquals("2026-12-31T00:00:00Z", result[0].updatedAt)
        assertEquals(true, result[1].isDeleted)
        assertEquals(50_000.0, result[1].currentBalance, 0.01)
        assertEquals(deletedTime, result[1].updatedAt)
    }

    @Test
    fun renewBudgetDates_advancesFullMonthAndWeeklyPeriods() {
        val (mStart, mEnd) = DomainCalculations.renewBudgetDates("2026-12-01", "2026-12-31", "monthly")
        assertEquals("2027-01-01", mStart)
        assertEquals("2027-01-31", mEnd)

        val (wStart, wEnd) = DomainCalculations.renewBudgetDates("2026-12-21", "2026-12-27", "weekly")
        assertEquals("2026-12-28", wStart)
        assertEquals("2027-01-03", wEnd)
    }

    @Test
    fun computeMonthlyTrend_aggregatesIncomeAndExpenseAcrossMonths() {
        val today = LocalDate.of(2026, 12, 31)
        val txs = listOf(
            TransactionEntity(id = "t1", transactionType = "income", amount = 5_000_000.0, date = "2026-11-05"),
            TransactionEntity(id = "t2", transactionType = "expense", amount = 2_000_000.0, date = "2026-11-12"),
            TransactionEntity(id = "t3", transactionType = "expense", amount = 1_500_000.0, date = "2026-12-10"),
            TransactionEntity(id = "t4", transactionType = "expense", amount = 999_000.0, date = "2026-12-15", isDeleted = true)
        )
        val trend = DomainCalculations.computeMonthlyTrend(txs, monthsCount = 3, today = today)
        assertEquals(3, trend.size)
        assertEquals("2026-10", trend[0].yearMonth)
        assertEquals(0.0, trend[0].income, 0.01)
        assertEquals("2026-11", trend[1].yearMonth)
        assertEquals(5_000_000.0, trend[1].income, 0.01)
        assertEquals(2_000_000.0, trend[1].expense, 0.01)
        assertEquals("2026-12", trend[2].yearMonth)
        assertEquals(1_500_000.0, trend[2].expense, 0.01)
    }
}
