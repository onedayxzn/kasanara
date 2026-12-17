package com.kasanara.app.data.repository

import androidx.room.withTransaction
import com.kasanara.app.data.backup.BackupBill
import com.kasanara.app.data.backup.BackupBudget
import com.kasanara.app.data.backup.BackupCategory
import com.kasanara.app.data.backup.BackupPayload
import com.kasanara.app.data.backup.BackupTransaction
import com.kasanara.app.data.backup.BackupWallet
import com.kasanara.app.data.db.BillEntity
import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.KasanaraDatabase
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID

class BudgetingRepository(private val db: KasanaraDatabase) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        coerceInputValues = true
    }

    val walletsFlow: Flow<List<WalletEntity>> = db.walletDao().observeAll()
    val categoriesFlow: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val budgetsFlow: Flow<List<BudgetEntity>> = db.budgetDao().observeAll()
    val transactionsFlow: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val billsFlow: Flow<List<BillEntity>> = db.billDao().observeAll()

    private fun nowIso(): String = Instant.now().toString()
    private fun newId(): String = UUID.randomUUID().toString()

    suspend fun seedDefaultsIfEmpty() {
        if (db.categoryDao().countAll() > 0) return
        val now = nowIso()
        val defaults = listOf(
            CategoryEntity(newId(), "Makanan", "expense", "#E85D35", "tag", false, now),
            CategoryEntity(newId(), "Transportasi", "expense", "#CC7722", "tag", false, now),
            CategoryEntity(newId(), "Utilitas", "expense", "#2A4056", "tag", false, now),
            CategoryEntity(newId(), "Belanja", "expense", "#7A5C3E", "tag", false, now),
            CategoryEntity(newId(), "Gaji", "income", "#003153", "tag", false, now)
        )
        db.categoryDao().upsertAll(defaults)
    }

    suspend fun recalculateBalances() {
        val now = nowIso()
        db.withTransaction {
            val wallets = db.walletDao().getActive()
            val txs = db.transactionDao().getActive()
            val updated = DomainCalculations.recalculateWalletBalances(wallets, txs, now)
            db.walletDao().upsertAll(updated)
        }
    }

    suspend fun saveWallet(
        name: String,
        walletType: String,
        initialBalance: Double,
        existingId: String? = null
    ) {
        val now = nowIso()
        val id = existingId ?: newId()
        db.walletDao().upsert(
            WalletEntity(
                id = id,
                name = name.trim(),
                walletType = walletType,
                initialBalance = initialBalance,
                currentBalance = initialBalance,
                updatedAt = now
            )
        )
        recalculateBalances()
    }

    suspend fun deleteWallet(id: String) {
        db.walletDao().softDelete(id, nowIso())
    }

    suspend fun saveCategory(name: String, categoryType: String, color: String) {
        db.categoryDao().upsert(
            CategoryEntity(
                id = newId(),
                name = name.trim(),
                categoryType = categoryType,
                color = color,
                updatedAt = nowIso()
            )
        )
    }

    suspend fun deleteCategory(id: String) {
        db.categoryDao().softDelete(id, nowIso())
    }

    suspend fun saveBudget(
        name: String,
        category: String,
        wallet: String?,
        amountLimit: Double,
        period: String,
        startDate: String,
        endDate: String,
        existingId: String? = null
    ) {
        db.budgetDao().upsert(
            BudgetEntity(
                id = existingId ?: newId(),
                name = name.trim(),
                category = category,
                wallet = wallet?.takeIf { it.isNotBlank() },
                amountLimit = amountLimit,
                period = period,
                startDate = startDate,
                endDate = endDate,
                updatedAt = nowIso()
            )
        )
    }

    suspend fun saveMultiWalletBudgets(
        baseName: String,
        category: String,
        period: String,
        startDate: String,
        endDate: String,
        allocations: List<Pair<String, Double>>
    ) {
        val now = nowIso()
        val wallets = db.walletDao().getActive().associateBy { it.id }
        val items = allocations.map { (walletId, limit) ->
            val wName = wallets[walletId]?.name ?: "Dompet"
            val label = if (baseName.isNotBlank()) "${baseName.trim()} ($wName)" else wName
            BudgetEntity(
                id = newId(),
                name = label,
                category = category,
                wallet = walletId,
                amountLimit = limit,
                period = period,
                startDate = startDate,
                endDate = endDate,
                updatedAt = now
            )
        }
        db.budgetDao().upsertAll(items)
    }

    suspend fun deleteBudget(id: String) {
        db.budgetDao().softDelete(id, nowIso())
    }

    suspend fun saveTransaction(
        transactionType: String,
        amount: Double,
        date: String,
        description: String,
        wallet: String,
        targetWallet: String? = null,
        category: String? = null,
        budget: String? = null,
        existingId: String? = null
    ) {
        db.transactionDao().upsert(
            TransactionEntity(
                id = existingId ?: newId(),
                transactionType = transactionType,
                amount = amount,
                date = date,
                description = description.trim(),
                wallet = wallet,
                targetWallet = if (transactionType == "transfer") targetWallet else null,
                category = if (transactionType == "transfer") null else category?.takeIf { it.isNotBlank() },
                budget = if (transactionType == "expense") budget?.takeIf { it.isNotBlank() } else null,
                updatedAt = nowIso()
            )
        )
        recalculateBalances()
    }

    suspend fun deleteTransaction(id: String) {
        db.transactionDao().softDelete(id, nowIso())
        recalculateBalances()
    }

    suspend fun saveBill(bill: BillEntity): BillEntity {
        val record = bill.copy(
            id = bill.id.ifBlank { newId() },
            title = bill.title.trim(),
            updatedAt = nowIso()
        )
        db.billDao().upsert(record)
        return record
    }

    suspend fun deleteBill(id: String) {
        db.billDao().softDelete(id, nowIso())
    }

    suspend fun payBill(bill: BillEntity, walletId: String, paidDate: String): BillEntity {
        saveTransaction(
            transactionType = "expense",
            amount = bill.amount,
            date = paidDate,
            description = "Tagihan: ${bill.title}",
            wallet = walletId,
            category = bill.category
        )
        val now = nowIso()
        val isRecurring = bill.frequency != "once"
        val updated = bill.copy(
            wallet = walletId,
            lastPaidAt = now,
            isPaid = !isRecurring,
            dueDate = if (isRecurring) DomainCalculations.advanceDueDate(bill.dueDate, bill.frequency, bill.intervalCount) else bill.dueDate,
            updatedAt = now
        )
        db.billDao().upsert(updated)
        return updated
    }

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            exportedAt = nowIso(),
            wallets = db.walletDao().getActive().map {
                BackupWallet(it.id, it.name, it.walletType, it.initialBalance, it.currentBalance, it.currency, it.isActive, it.isDeleted, it.updatedAt)
            },
            categories = db.categoryDao().getActive().map {
                BackupCategory(it.id, it.name, it.categoryType, it.color, it.icon, it.isDeleted, it.updatedAt)
            },
            budgets = db.budgetDao().getActive().map {
                BackupBudget(it.id, it.name, it.category, it.wallet, it.amountLimit, it.period, it.startDate, it.endDate, it.isDeleted, it.updatedAt)
            },
            transactions = db.transactionDao().getActive().map {
                BackupTransaction(it.id, it.transactionType, it.amount, it.date, it.description, it.wallet, it.targetWallet, it.category, it.budget, it.isDeleted, it.updatedAt)
            },
            bills = db.billDao().getActive().map {
                BackupBill(it.id, it.title, it.amount, it.dueDate, it.frequency, it.intervalCount, it.remindDaysBefore, it.remindTime, it.wallet, it.category, it.notes, it.isPaid, it.lastPaidAt, it.isDeleted, it.updatedAt)
            }
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Int {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        db.withTransaction {
            if (payload.wallets.isNotEmpty()) {
                db.walletDao().upsertAll(payload.wallets.map {
                    WalletEntity(it.id, it.name, it.walletType, it.initialBalance, it.currentBalance, it.currency, it.isActive, it.isDeleted, it.updatedAt)
                })
            }
            if (payload.categories.isNotEmpty()) {
                db.categoryDao().upsertAll(payload.categories.map {
                    CategoryEntity(it.id, it.name, it.categoryType, it.color, it.icon, it.isDeleted, it.updatedAt)
                })
            }
            if (payload.budgets.isNotEmpty()) {
                db.budgetDao().upsertAll(payload.budgets.map {
                    BudgetEntity(it.id, it.name, it.category, it.wallet, it.amountLimit, it.period, it.startDate, it.endDate, it.isDeleted, it.updatedAt)
                })
            }
            if (payload.transactions.isNotEmpty()) {
                db.transactionDao().upsertAll(payload.transactions.map {
                    TransactionEntity(it.id, it.transactionType, it.amount, it.date, it.description, it.wallet, it.targetWallet, it.category, it.budget, it.isDeleted, it.updatedAt)
                })
            }
            if (payload.bills.isNotEmpty()) {
                db.billDao().upsertAll(payload.bills.map {
                    BillEntity(it.id, it.title, it.amount, it.dueDate, it.frequency, it.intervalCount, it.remindDaysBefore, it.remindTime, it.wallet, it.category, it.notes, it.isPaid, it.lastPaidAt, it.isDeleted, it.updatedAt)
                })
            }
        }
        recalculateBalances()
        return payload.wallets.size + payload.transactions.size + payload.budgets.size + payload.bills.size
    }
}
