package com.kasanara.app.data.repository

import androidx.room.withTransaction
import com.kasanara.app.data.backup.BackupBill
import com.kasanara.app.data.backup.BackupBudget
import com.kasanara.app.data.backup.BackupCategory
import com.kasanara.app.data.backup.BackupDebt
import com.kasanara.app.data.backup.BackupDebtPayment
import com.kasanara.app.data.backup.BackupPayload
import com.kasanara.app.data.backup.BackupRecurringRule
import com.kasanara.app.data.backup.BackupTransaction
import com.kasanara.app.data.backup.BackupWallet
import com.kasanara.app.data.db.BillEntity
import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.DebtEntity
import com.kasanara.app.data.db.DebtPaymentEntity
import com.kasanara.app.data.db.KasanaraDatabase
import com.kasanara.app.data.db.RecurringRuleEntity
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
    val debtsFlow: Flow<List<DebtEntity>> = db.debtDao().observeAll()
    val debtPaymentsFlow: Flow<List<DebtPaymentEntity>> = db.debtPaymentDao().observeAll()
    val recurringRulesFlow: Flow<List<RecurringRuleEntity>> = db.recurringRuleDao().observeAll()

    private fun nowIso(): String = Instant.now().toString()
    private fun newId(): String = UUID.randomUUID().toString()

    suspend fun seedDefaultsIfEmpty() {
        db.withTransaction {
            if (db.categoryDao().countAll() > 0) return@withTransaction
            val now = nowIso()
            val defaults = listOf(
                CategoryEntity("default-makanan", "Makanan", "expense", "#E85D35", "tag", false, now),
                CategoryEntity("default-transportasi", "Transportasi", "expense", "#CC7722", "tag", false, now),
                CategoryEntity("default-utilitas", "Utilitas", "expense", "#2A4056", "tag", false, now),
                CategoryEntity("default-belanja", "Belanja", "expense", "#7A5C3E", "tag", false, now),
                CategoryEntity("default-gaji", "Gaji", "income", "#003153", "tag", false, now)
            )
            db.categoryDao().upsertAll(defaults)
        }
    }

    suspend fun deduplicateCategories(): Int {
        val now = nowIso()
        var removedCount = 0
        db.withTransaction {
            val activeCats = db.categoryDao().getActive()
            val usage = HashMap<String, Int>()
            db.transactionDao().getActive().forEach { tx ->
                tx.category?.takeIf { it.isNotBlank() }?.let { usage[it] = (usage[it] ?: 0) + 1 }
            }
            db.budgetDao().getActive().forEach { b ->
                if (b.category.isNotBlank()) usage[b.category] = (usage[b.category] ?: 0) + 1
            }
            db.billDao().getActive().forEach { bill ->
                if (bill.category.isNotBlank()) usage[bill.category] = (usage[bill.category] ?: 0) + 1
            }

            val plan = DomainCalculations.planCategoryDeduplication(activeCats, usage)
            if (plan.remap.isEmpty()) return@withTransaction

            for ((oldId, targetId) in plan.remap) {
                db.transactionDao().remapCategory(oldId, targetId, now)
                db.budgetDao().remapCategory(oldId, targetId, now)
                db.billDao().remapCategory(oldId, targetId, now)
                db.categoryDao().softDelete(oldId, now)
            }
            removedCount = plan.duplicateIds.size
        }
        return removedCount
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

    suspend fun saveCategory(name: String, categoryType: String, color: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val targetKey = DomainCalculations.categoryDedupKey(trimmed, categoryType)
        val exists = db.categoryDao().getActive().any {
            DomainCalculations.categoryDedupKey(it.name, it.categoryType) == targetKey
        }
        if (exists) return false
        db.categoryDao().upsert(
            CategoryEntity(
                id = newId(),
                name = trimmed,
                categoryType = categoryType,
                color = color,
                updatedAt = nowIso()
            )
        )
        return true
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

    suspend fun renewBudgets(items: List<BudgetEntity>) {
        if (items.isEmpty()) return
        val now = nowIso()
        val existingKeys = db.budgetDao().getActive()
            .map { Triple(it.category, it.wallet ?: "", it.startDate to it.endDate) }
            .toHashSet()
        val renewed = items.mapNotNull { b ->
            val (nextStart, nextEnd) = DomainCalculations.renewBudgetDates(b.startDate, b.endDate, b.period)
            val key = Triple(b.category, b.wallet ?: "", nextStart to nextEnd)
            if (existingKeys.contains(key)) return@mapNotNull null
            existingKeys.add(key)
            b.copy(
                id = newId(),
                startDate = nextStart,
                endDate = nextEnd,
                isDeleted = false,
                updatedAt = now
            )
        }
        if (renewed.isNotEmpty()) {
            db.budgetDao().upsertAll(renewed)
        }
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

    suspend fun saveDebt(
        debtType: String,
        personName: String,
        title: String,
        totalAmount: Double,
        date: String,
        dueDate: String,
        wallet: String,
        affectWallet: Boolean,
        isInstallment: Boolean,
        installmentFrequency: String,
        installmentCount: Int,
        notes: String,
        existingId: String? = null
    ) {
        val now = nowIso()
        val id = existingId ?: newId()
        db.withTransaction {
            val existing = existingId?.let { db.debtDao().getById(it) }
            val existingPayments = existingId?.let { db.debtPaymentDao().getByDebtId(it) }.orEmpty()
            val paidAmount = existingPayments.sumOf { it.amount }
            val shouldRecordTx = affectWallet && wallet.isNotBlank()
            val txType = if (debtType == "payable") "debt_in" else "debt_out"
            val txDescPrefix = if (debtType == "payable") "Hutang dari" else "Piutang ke"
            val txDesc = buildString {
                append("$txDescPrefix ${personName.trim()}")
                if (title.isNotBlank()) append(" - ${title.trim()}")
            }

            var initialTxId = existing?.initialTxId
            if (shouldRecordTx) {
                val txId = initialTxId ?: newId()
                db.transactionDao().upsert(
                    TransactionEntity(
                        id = txId,
                        transactionType = txType,
                        amount = totalAmount,
                        date = date,
                        description = txDesc,
                        wallet = wallet,
                        targetWallet = null,
                        category = null,
                        budget = null,
                        isDeleted = false,
                        updatedAt = now
                    )
                )
                initialTxId = txId
            } else if (!initialTxId.isNullOrBlank()) {
                db.transactionDao().softDelete(initialTxId, now)
                initialTxId = null
            }

            db.debtDao().upsert(
                DebtEntity(
                    id = id,
                    debtType = debtType,
                    personName = personName.trim(),
                    title = title.trim(),
                    totalAmount = totalAmount,
                    paidAmount = paidAmount,
                    date = date,
                    dueDate = dueDate.trim(),
                    wallet = wallet,
                    affectWallet = shouldRecordTx,
                    status = DomainCalculations.computeDebtStatus(totalAmount, paidAmount),
                    isInstallment = isInstallment,
                    installmentFrequency = if (isInstallment) installmentFrequency else "none",
                    installmentCount = if (isInstallment) installmentCount.coerceAtLeast(0) else 0,
                    notes = notes.trim(),
                    initialTxId = initialTxId,
                    isDeleted = false,
                    updatedAt = now
                )
            )
        }
        recalculateBalances()
    }

    suspend fun recordDebtPayment(
        debt: DebtEntity,
        amount: Double,
        date: String,
        wallet: String,
        affectWallet: Boolean,
        notes: String
    ) {
        val now = nowIso()
        val paymentId = newId()
        db.withTransaction {
            val shouldRecordTx = affectWallet && wallet.isNotBlank()
            val txId = if (shouldRecordTx) newId() else null
            if (txId != null) {
                val txType = if (debt.debtType == "payable") "debt_out" else "debt_in"
                val descPrefix = if (debt.debtType == "payable") "Bayar hutang ke" else "Terima piutang dari"
                val desc = buildString {
                    append("$descPrefix ${debt.personName}")
                    if (debt.title.isNotBlank()) append(" - ${debt.title}")
                }
                db.transactionDao().upsert(
                    TransactionEntity(
                        id = txId,
                        transactionType = txType,
                        amount = amount,
                        date = date,
                        description = desc,
                        wallet = wallet,
                        targetWallet = null,
                        category = null,
                        budget = null,
                        isDeleted = false,
                        updatedAt = now
                    )
                )
            }

            db.debtPaymentDao().upsert(
                DebtPaymentEntity(
                    id = paymentId,
                    debtId = debt.id,
                    amount = amount,
                    date = date,
                    wallet = wallet,
                    affectWallet = shouldRecordTx,
                    notes = notes.trim(),
                    transactionId = txId,
                    isDeleted = false,
                    updatedAt = now
                )
            )

            val allPayments = db.debtPaymentDao().getByDebtId(debt.id)
            val totalPaid = allPayments.sumOf { it.amount }
            val nextStatus = DomainCalculations.computeDebtStatus(debt.totalAmount, totalPaid)
            val nextDueDate = if (
                nextStatus != "paid" &&
                debt.isInstallment &&
                debt.installmentFrequency != "none" &&
                debt.dueDate.isNotBlank()
            ) {
                DomainCalculations.advanceDueDate(debt.dueDate, debt.installmentFrequency)
            } else {
                debt.dueDate
            }
            db.debtDao().upsert(
                debt.copy(
                    paidAmount = totalPaid,
                    status = nextStatus,
                    dueDate = nextDueDate,
                    updatedAt = now
                )
            )
        }
        recalculateBalances()
    }

    suspend fun deleteDebtPayment(paymentId: String) {
        val now = nowIso()
        db.withTransaction {
            val payment = db.debtPaymentDao().getById(paymentId) ?: return@withTransaction
            db.debtPaymentDao().softDelete(paymentId, now)
            payment.transactionId?.takeIf { it.isNotBlank() }?.let {
                db.transactionDao().softDelete(it, now)
            }
            val debt = db.debtDao().getById(payment.debtId) ?: return@withTransaction
            val remainingPayments = db.debtPaymentDao().getByDebtId(debt.id)
            val totalPaid = remainingPayments.sumOf { it.amount }
            db.debtDao().upsert(
                debt.copy(
                    paidAmount = totalPaid,
                    status = DomainCalculations.computeDebtStatus(debt.totalAmount, totalPaid),
                    updatedAt = now
                )
            )
        }
        recalculateBalances()
    }

    suspend fun deleteDebt(id: String) {
        val now = nowIso()
        db.withTransaction {
            val debt = db.debtDao().getById(id)
            debt?.initialTxId?.takeIf { it.isNotBlank() }?.let {
                db.transactionDao().softDelete(it, now)
            }
            val payments = db.debtPaymentDao().getByDebtId(id)
            payments.forEach { p ->
                p.transactionId?.takeIf { it.isNotBlank() }?.let {
                    db.transactionDao().softDelete(it, now)
                }
            }
            db.debtPaymentDao().softDeleteByDebtId(id, now)
            db.debtDao().softDelete(id, now)
        }
        recalculateBalances()
    }

    suspend fun saveRecurringRule(
        transactionType: String,
        amount: Double,
        description: String,
        wallet: String,
        category: String?,
        frequency: String,
        nextDate: String
    ) {
        db.recurringRuleDao().upsert(
            RecurringRuleEntity(
                id = newId(),
                transactionType = transactionType,
                amount = amount,
                description = description.trim(),
                wallet = wallet,
                category = category?.takeIf { it.isNotBlank() },
                frequency = frequency,
                nextDate = nextDate,
                isActive = true,
                isDeleted = false,
                updatedAt = nowIso()
            )
        )
    }

    suspend fun toggleRecurringRule(rule: RecurringRuleEntity) {
        db.recurringRuleDao().upsert(
            rule.copy(isActive = !rule.isActive, updatedAt = nowIso())
        )
    }

    suspend fun deleteRecurringRule(id: String) {
        db.recurringRuleDao().softDelete(id, nowIso())
    }

    suspend fun processDueRecurringRules(today: String = java.time.LocalDate.now().toString()): Int {
        val rules = db.recurringRuleDao().getActive().filter { it.isActive && it.nextDate.isNotBlank() && it.nextDate <= today }
        if (rules.isEmpty()) return 0
        val now = nowIso()
        var postedCount = 0
        db.withTransaction {
            for (rule in rules) {
                var cursorDate = rule.nextDate
                var guard = 0
                while (cursorDate <= today && guard < 24) {
                    db.transactionDao().upsert(
                        TransactionEntity(
                            id = newId(),
                            transactionType = rule.transactionType,
                            amount = rule.amount,
                            date = cursorDate,
                            description = rule.description.ifBlank { if (rule.transactionType == "income") "Pemasukan Rutin" else "Pengeluaran Rutin" },
                            wallet = rule.wallet,
                            targetWallet = null,
                            category = rule.category,
                            budget = null,
                            isDeleted = false,
                            updatedAt = now
                        )
                    )
                    postedCount++
                    val advanced = DomainCalculations.advanceDueDate(cursorDate, rule.frequency)
                    if (advanced == cursorDate) break
                    cursorDate = advanced
                    guard++
                }
                db.recurringRuleDao().upsert(rule.copy(nextDate = cursorDate, updatedAt = now))
            }
        }
        if (postedCount > 0) recalculateBalances()
        return postedCount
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
            },
            debts = db.debtDao().getActive().map {
                BackupDebt(it.id, it.debtType, it.personName, it.title, it.totalAmount, it.paidAmount, it.date, it.dueDate, it.wallet, it.affectWallet, it.status, it.isInstallment, it.installmentFrequency, it.installmentCount, it.notes, it.initialTxId, it.isDeleted, it.updatedAt)
            },
            debtPayments = db.debtPaymentDao().getActive().map {
                BackupDebtPayment(it.id, it.debtId, it.amount, it.date, it.wallet, it.affectWallet, it.notes, it.transactionId, it.isDeleted, it.updatedAt)
            },
            recurringRules = db.recurringRuleDao().getActive().map {
                BackupRecurringRule(it.id, it.transactionType, it.amount, it.description, it.wallet, it.category, it.frequency, it.nextDate, it.isActive, it.isDeleted, it.updatedAt)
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
            if (payload.debts.isNotEmpty()) {
                db.debtDao().upsertAll(payload.debts.map {
                    DebtEntity(it.id, it.debtType, it.personName, it.title, it.totalAmount, it.paidAmount, it.date, it.dueDate, it.wallet, it.affectWallet, it.status, it.isInstallment, it.installmentFrequency, it.installmentCount, it.notes, it.initialTxId, it.isDeleted, it.updatedAt)
                })
            }
            if (payload.debtPayments.isNotEmpty()) {
                db.debtPaymentDao().upsertAll(payload.debtPayments.map {
                    DebtPaymentEntity(it.id, it.debtId, it.amount, it.date, it.wallet, it.affectWallet, it.notes, it.transactionId, it.isDeleted, it.updatedAt)
                })
            }
            if (payload.recurringRules.isNotEmpty()) {
                db.recurringRuleDao().upsertAll(payload.recurringRules.map {
                    RecurringRuleEntity(it.id, it.transactionType, it.amount, it.description, it.wallet, it.category, it.frequency, it.nextDate, it.isActive, it.isDeleted, it.updatedAt)
                })
            }
        }
        recalculateBalances()
        deduplicateCategories()
        processDueRecurringRules()
        return payload.wallets.size + payload.transactions.size + payload.budgets.size + payload.bills.size + payload.debts.size + payload.debtPayments.size + payload.recurringRules.size
    }
}
