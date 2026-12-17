package com.kasanara.app

import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import com.kasanara.app.data.repository.DomainCalculations
import org.junit.Assert.assertEquals
import org.junit.Test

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
}
