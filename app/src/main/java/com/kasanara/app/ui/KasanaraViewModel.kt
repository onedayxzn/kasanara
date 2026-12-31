package com.kasanara.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kasanara.app.data.db.BillEntity
import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.DebtEntity
import com.kasanara.app.data.db.DebtPaymentEntity
import com.kasanara.app.data.db.KasanaraDatabase
import com.kasanara.app.data.db.RecurringRuleEntity
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import com.kasanara.app.data.repository.BudgetProgress
import com.kasanara.app.data.repository.BudgetingRepository
import com.kasanara.app.data.repository.DebtItemView
import com.kasanara.app.data.repository.DebtSummary
import com.kasanara.app.data.repository.DomainCalculations
import com.kasanara.app.data.repository.GroupedBudget
import com.kasanara.app.data.repository.UpcomingBill
import com.kasanara.app.data.sync.GoogleSheetsConfig
import com.kasanara.app.data.sync.GoogleSheetsSyncService
import com.kasanara.app.notifications.BillReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KasanaraViewModel(application: Application) : AndroidViewModel(application) {
    private val db = KasanaraDatabase.getInstance(application)
    private val repo = BudgetingRepository(db)
    private val sheetsService = GoogleSheetsSyncService(application)
    private val prefs = application.getSharedPreferences("kasanara_prefs", Context.MODE_PRIVATE)

    private val _appLockEnabled = MutableStateFlow(prefs.getBoolean("app_lock_enabled", false))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _sheetsConfig = MutableStateFlow(sheetsService.getConfig())
    val sheetsConfig: StateFlow<GoogleSheetsConfig> = _sheetsConfig.asStateFlow()

    private val _sheetsSyncing = MutableStateFlow(false)
    val sheetsSyncing: StateFlow<Boolean> = _sheetsSyncing.asStateFlow()

    private val _sheetsMessage = MutableStateFlow("")
    val sheetsMessage: StateFlow<String> = _sheetsMessage.asStateFlow()

    private var autoSyncJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    val wallets: StateFlow<List<WalletEntity>> = repo.walletsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repo.categoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repo.budgetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repo.transactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bills: StateFlow<List<BillEntity>> = repo.billsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<DebtEntity>> = repo.debtsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debtPayments: StateFlow<List<DebtPaymentEntity>> = repo.debtPaymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringRules: StateFlow<List<RecurringRuleEntity>> = repo.recurringRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalBalance: StateFlow<Double> = wallets
        .map { list -> list.filter { it.isActive }.sumOf { it.currentBalance } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val budgetProgressList: StateFlow<List<BudgetProgress>> = combine(
        budgets, transactions, categories, wallets
    ) { b, t, c, w ->
        DomainCalculations.computeBudgetProgress(b, t, c, w)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groupedBudgets: StateFlow<List<GroupedBudget>> = combine(
        budgetProgressList, transactions, categories, wallets
    ) { p, t, c, w ->
        DomainCalculations.computeGroupedBudgets(p, t, c, w)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingBills: StateFlow<List<UpcomingBill>> = combine(
        bills, categories, wallets
    ) { b, c, w ->
        DomainCalculations.buildUpcomingBills(b, c, w)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dueBillsCount: StateFlow<Int> = upcomingBills
        .map { list -> list.count { it.daysLeft <= 3L } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val debtViews: StateFlow<List<DebtItemView>> = combine(
        debts, debtPayments, wallets
    ) { d, p, w ->
        DomainCalculations.buildDebtViews(d, p, w)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debtSummary: StateFlow<DebtSummary> = debts
        .map { DomainCalculations.computeDebtSummary(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            DebtSummary(0.0, 0.0, 0.0, 0, 0, 0)
        )

    init {
        viewModelScope.launch {
            repo.seedDefaultsIfEmpty()
            repo.deduplicateCategories()
            repo.processDueRecurringRules()
            BillReminderScheduler.resyncAll(getApplication(), db.billDao().getActive())
            scheduleAutoSync(immediate = true)
        }
        registerNetworkCallback()
    }

    private fun isOnlineNow(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkCallback() {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scheduleAutoSync(immediate = false)
            }
        }
        networkCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    override fun onCleared() {
        super.onCleared()
        networkCallback?.let { cb ->
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
    }

    private fun scheduleAutoSync(immediate: Boolean = false) {
        val cfg = sheetsService.getConfig()
        if (!cfg.isConnected || !cfg.autoSync || !isOnlineNow()) return
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            if (!immediate) delay(1200L)
            if (_sheetsSyncing.value) return@launch
            _sheetsSyncing.value = true
            runCatching {
                val res = sheetsService.syncTwoWay(db)
                BillReminderScheduler.resyncAll(getApplication(), db.billDao().getActive())
                _sheetsConfig.value = sheetsService.getConfig()
                _sheetsMessage.value = "Auto-sync: +${res.pushed} kirim, +${res.pulled} tarik"
            }
            _sheetsSyncing.value = false
        }
    }

    fun saveWallet(name: String, walletType: String, initialBalance: Double, existingId: String? = null) {
        viewModelScope.launch {
            repo.saveWallet(name, walletType, initialBalance, existingId)
            scheduleAutoSync()
        }
    }

    fun deleteWallet(id: String) {
        viewModelScope.launch {
            repo.deleteWallet(id)
            scheduleAutoSync()
        }
    }

    fun saveCategory(name: String, categoryType: String, color: String, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val created = repo.saveCategory(name, categoryType, color)
            if (created) scheduleAutoSync()
            onResult?.invoke(created)
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repo.deleteCategory(id)
            scheduleAutoSync()
        }
    }

    fun saveBudget(
        name: String,
        category: String,
        wallet: String?,
        amountLimit: Double,
        period: String,
        startDate: String,
        endDate: String,
        existingId: String? = null
    ) {
        viewModelScope.launch {
            repo.saveBudget(name, category, wallet, amountLimit, period, startDate, endDate, existingId)
            scheduleAutoSync()
        }
    }

    fun saveMultiWalletBudgets(
        baseName: String,
        category: String,
        period: String,
        startDate: String,
        endDate: String,
        allocations: List<Pair<String, Double>>
    ) {
        viewModelScope.launch {
            repo.saveMultiWalletBudgets(baseName, category, period, startDate, endDate, allocations)
            scheduleAutoSync()
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repo.deleteBudget(id)
            scheduleAutoSync()
        }
    }

    fun renewBudgets(items: List<BudgetEntity>) {
        viewModelScope.launch {
            repo.renewBudgets(items)
            scheduleAutoSync()
        }
    }

    fun saveTransactionWithSplit(
        transactionType: String,
        amount: Double,
        date: String,
        description: String,
        wallet: String,
        targetWallet: String?,
        category: String?,
        budgetId: String?,
        targetBudget: BudgetProgress?,
        donorBudgetId: String?,
        existingId: String? = null
    ) {
        viewModelScope.launch {
            if (existingId == null && transactionType == "expense" && !donorBudgetId.isNullOrBlank() && targetBudget != null) {
                val split = DomainCalculations.splitOverBudgetAmount(amount, targetBudget.remainingAmount)
                if (split.coveredByTarget > 0) {
                    repo.saveTransaction(
                        transactionType, split.coveredByTarget, date, description, wallet, null, category, targetBudget.budget.id
                    )
                }
                if (split.coveredByDonor > 0) {
                    val desc = if (description.isNotBlank()) "$description (tambahan budget lain)" else "Tambahan dari budget lain"
                    repo.saveTransaction(
                        transactionType, split.coveredByDonor, date, desc, wallet, null, category, donorBudgetId
                    )
                }
            } else {
                val finalBudget = if (transactionType == "expense") budgetId ?: targetBudget?.budget?.id else null
                repo.saveTransaction(transactionType, amount, date, description, wallet, targetWallet, category, finalBudget, existingId)
            }
            scheduleAutoSync()
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repo.deleteTransaction(id)
            scheduleAutoSync()
        }
    }

    fun saveBill(bill: BillEntity) {
        viewModelScope.launch {
            val saved = repo.saveBill(bill)
            BillReminderScheduler.schedule(getApplication(), saved)
            scheduleAutoSync()
        }
    }

    fun deleteBill(id: String) {
        viewModelScope.launch {
            repo.deleteBill(id)
            BillReminderScheduler.cancel(getApplication(), id)
            scheduleAutoSync()
        }
    }

    fun payBill(bill: BillEntity, walletId: String, paidDate: String) {
        viewModelScope.launch {
            val updated = repo.payBill(bill, walletId, paidDate)
            BillReminderScheduler.schedule(getApplication(), updated)
            scheduleAutoSync()
        }
    }

    fun saveDebt(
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
        viewModelScope.launch {
            repo.saveDebt(debtType, personName, title, totalAmount, date, dueDate, wallet, affectWallet, isInstallment, installmentFrequency, installmentCount, notes, existingId)
            scheduleAutoSync()
        }
    }

    fun recordDebtPayment(
        debt: DebtEntity,
        amount: Double,
        date: String,
        wallet: String,
        affectWallet: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            repo.recordDebtPayment(debt, amount, date, wallet, affectWallet, notes)
            scheduleAutoSync()
        }
    }

    fun deleteDebtPayment(paymentId: String) {
        viewModelScope.launch {
            repo.deleteDebtPayment(paymentId)
            scheduleAutoSync()
        }
    }

    fun deleteDebt(id: String) {
        viewModelScope.launch {
            repo.deleteDebt(id)
            scheduleAutoSync()
        }
    }

    fun saveRecurringRule(
        transactionType: String,
        amount: Double,
        description: String,
        wallet: String,
        category: String?,
        frequency: String,
        nextDate: String
    ) {
        viewModelScope.launch {
            repo.saveRecurringRule(transactionType, amount, description, wallet, category, frequency, nextDate)
            repo.processDueRecurringRules()
            scheduleAutoSync()
        }
    }

    fun toggleRecurringRule(rule: RecurringRuleEntity) {
        viewModelScope.launch {
            repo.toggleRecurringRule(rule)
            scheduleAutoSync()
        }
    }

    fun deleteRecurringRule(id: String) {
        viewModelScope.launch {
            repo.deleteRecurringRule(id)
            scheduleAutoSync()
        }
    }

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    suspend fun importBackupJson(rawJson: String): Int {
        val count = repo.importBackupJson(rawJson)
        BillReminderScheduler.resyncAll(getApplication(), db.billDao().getActive())
        return count
    }

    fun saveSheetsConfig(clientId: String, spreadsheetId: String) {
        sheetsService.saveConfig(clientId = clientId, spreadsheetId = spreadsheetId)
        _sheetsConfig.value = sheetsService.getConfig()
    }

    fun connectGoogle(activityContext: Context, clientId: String = "") {
        runCatching {
            sheetsService.launchGoogleSignIn(activityContext, clientId)
            _sheetsConfig.value = sheetsService.getConfig()
        }.onFailure {
            _sheetsMessage.value = it.message ?: "Gagal membuka login Google."
        }
    }

    fun handleOAuthUri(uri: Uri) {
        if (uri.scheme != "com.kasanara.app") return
        viewModelScope.launch {
            _sheetsSyncing.value = true
            runCatching {
                sheetsService.handleOAuthRedirect(uri)
                _sheetsConfig.value = sheetsService.getConfig()
                val res = sheetsService.syncTwoWay(db)
                BillReminderScheduler.resyncAll(getApplication(), db.billDao().getActive())
                _sheetsConfig.value = sheetsService.getConfig()
                _sheetsMessage.value = "Terhubung & sinkron: +${res.pushed} kirim, +${res.pulled} tarik"
            }.onFailure {
                _sheetsMessage.value = it.message ?: "Gagal menghubungkan Google."
            }
            _sheetsSyncing.value = false
        }
    }

    fun syncGoogleSheets() {
        viewModelScope.launch {
            _sheetsSyncing.value = true
            runCatching {
                val res = sheetsService.syncTwoWay(db)
                BillReminderScheduler.resyncAll(getApplication(), db.billDao().getActive())
                _sheetsConfig.value = sheetsService.getConfig()
                _sheetsMessage.value = "Sinkron selesai: +${res.pushed} kirim, +${res.pulled} tarik"
            }.onFailure {
                _sheetsMessage.value = it.message ?: "Gagal sinkronisasi."
            }
            _sheetsSyncing.value = false
        }
    }

    fun disconnectGoogle() {
        sheetsService.disconnect()
        _sheetsConfig.value = sheetsService.getConfig()
        _sheetsMessage.value = "Akun Google diputuskan."
    }

    fun setAutoSync(enabled: Boolean) {
        sheetsService.saveConfig(autoSync = enabled)
        _sheetsConfig.value = sheetsService.getConfig()
        if (enabled) scheduleAutoSync(immediate = true)
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("app_lock_enabled", enabled).apply()
        _appLockEnabled.value = enabled
    }
}
