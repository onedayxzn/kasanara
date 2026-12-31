package com.kasanara.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasanara.app.data.db.RecurringRuleEntity
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.export.MutasiPdfGenerator
import com.kasanara.app.ui.KasanaraViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.kasanara.app.ui.components.UkiyoButton
import com.kasanara.app.ui.components.UkiyoCard
import com.kasanara.app.ui.components.UkiyoConfirmDialog
import com.kasanara.app.ui.components.UkiyoDateField
import com.kasanara.app.ui.components.UkiyoDropdownField
import com.kasanara.app.ui.components.formatIdr
import com.kasanara.app.ui.components.todayIso
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Ochre
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight
import kotlin.math.max

@Composable
fun TransactionsScreen(vm: KasanaraViewModel) {
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val budgetProgressList by vm.budgetProgressList.collectAsStateWithLifecycle()
    val recurringRules by vm.recurringRules.collectAsStateWithLifecycle()

    val walletMap = remember(wallets) { wallets.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var searchQuery by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    var filterType by remember { mutableStateOf("") }
    var filterWallet by remember { mutableStateOf("") }
    var filterStart by remember { mutableStateOf("") }
    var filterEnd by remember { mutableStateOf("") }

    val activeFilterCount = listOf(filterType, filterWallet, filterStart, filterEnd).count { it.isNotBlank() }

    val filtered = remember(transactions, searchQuery, filterType, filterWallet, filterStart, filterEnd) {
        transactions.filter { tx ->
            if (filterType.isNotBlank() && tx.transactionType != filterType) return@filter false
            if (filterWallet.isNotBlank() && tx.wallet != filterWallet && tx.targetWallet != filterWallet) return@filter false
            if (filterStart.isNotBlank() && tx.date < filterStart) return@filter false
            if (filterEnd.isNotBlank() && tx.date > filterEnd) return@filter false
            if (searchQuery.isNotBlank() && !tx.description.contains(searchQuery, ignoreCase = true)) return@filter false
            true
        }
    }

    val visibleList = remember(filtered) { filtered.take(30) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showMutasiDialog by remember { mutableStateOf(false) }
    var deleteConfirmTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var deleteConfirmRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }
    var rType by remember { mutableStateOf("income") }
    var rAmount by remember { mutableStateOf("") }
    var rDesc by remember { mutableStateOf("") }
    var rWallet by remember { mutableStateOf("") }
    var rCategory by remember { mutableStateOf("") }
    var rFreq by remember { mutableStateOf("monthly") }
    var rNextDate by remember { mutableStateOf(todayIso()) }
    var mutasiWallet by remember { mutableStateOf("") }
    var mutasiType by remember { mutableStateOf("") }
    var mutasiStart by remember { mutableStateOf(todayIso().take(8) + "01") }
    var mutasiEnd by remember { mutableStateOf(todayIso()) }
    var mutasiStatus by remember { mutableStateOf("") }

    val mutasiFiltered = remember(transactions, mutasiWallet, mutasiType, mutasiStart, mutasiEnd) {
        transactions.filter { tx ->
            if (mutasiType.isNotBlank() && tx.transactionType != mutasiType) return@filter false
            if (mutasiWallet.isNotBlank() && tx.wallet != mutasiWallet && tx.targetWallet != mutasiWallet) return@filter false
            if (mutasiStart.isNotBlank() && tx.date < mutasiStart) return@filter false
            if (mutasiEnd.isNotBlank() && tx.date > mutasiEnd) return@filter false
            true
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val wLabel = walletMap[mutasiWallet]?.name ?: "Semua Dompet"
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        MutasiPdfGenerator.writePdfToStream(
                            out = out,
                            transactions = mutasiFiltered,
                            wallets = wallets,
                            categories = categories,
                            walletFilterName = wLabel,
                            startDate = mutasiStart,
                            endDate = mutasiEnd
                        )
                    }
                }
            }.onSuccess {
                mutasiStatus = "PDF mutasi berhasil disimpan."
            }.onFailure {
                mutasiStatus = "Gagal menyimpan PDF: ${it.message}"
            }
        }
    }

    var showDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var formType by remember { mutableStateOf("expense") }
    var formWallet by remember { mutableStateOf("") }
    var formTargetWallet by remember { mutableStateOf("") }
    var formCategory by remember { mutableStateOf("") }
    var formBudget by remember { mutableStateOf("") }
    var formAmount by remember { mutableStateOf("") }
    var formDate by remember { mutableStateOf(todayIso()) }
    var formDesc by remember { mutableStateOf("") }
    var donorBudgetId by remember { mutableStateOf("") }

    val matchingBudgets = remember(formType, formCategory, formWallet, budgetProgressList) {
        if (formType != "expense" || formCategory.isBlank()) emptyList()
        else budgetProgressList.filter { b ->
            b.budget.category == formCategory &&
                (formWallet.isBlank() || b.budget.wallet.isNullOrBlank() || b.budget.wallet == formWallet)
        }
    }

    LaunchedEffect(formCategory, formWallet, formType) {
        if (formBudget.isNotBlank() && matchingBudgets.none { it.budget.id == formBudget }) {
            formBudget = ""
        }
        donorBudgetId = ""
    }

    val activeTargetBudget = remember(formType, formBudget, formWallet, matchingBudgets) {
        if (formType != "expense") null
        else if (formBudget.isNotBlank()) matchingBudgets.firstOrNull { it.budget.id == formBudget }
        else matchingBudgets.firstOrNull { it.budget.wallet == formWallet }
            ?: matchingBudgets.firstOrNull { it.budget.wallet.isNullOrBlank() }
    }

    val amountVal = formAmount.toDoubleOrNull() ?: 0.0
    val excessAmount = remember(editingTx, activeTargetBudget, amountVal) {
        if (editingTx != null || activeTargetBudget == null || amountVal <= 0.0) 0.0
        else max(0.0, amountVal - max(0.0, activeTargetBudget.remainingAmount))
    }

    val donorBudgets = remember(activeTargetBudget, budgetProgressList, formCategory) {
        if (activeTargetBudget == null) emptyList()
        else budgetProgressList
            .filter { it.budget.id != activeTargetBudget.budget.id && it.remainingAmount > 0.0 }
            .sortedBy { if (it.budget.category == formCategory) 0 else 1 }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Catatan Transaksi", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Sumi)
                        Text("${filtered.size} transaksi tercatat", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = IndigoInk)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UkiyoButton(
                            text = "Rutin",
                            containerColor = WashiLight,
                            contentColor = Sumi,
                            enabled = wallets.isNotEmpty(),
                            onClick = {
                                if (rWallet.isBlank()) rWallet = wallets.firstOrNull()?.id ?: ""
                                showRecurringDialog = true
                            }
                        )
                        UkiyoButton(
                            text = "Mutasi",
                            containerColor = Prussian,
                            enabled = transactions.isNotEmpty(),
                            onClick = {
                                mutasiStatus = ""
                                mutasiWallet = filterWallet
                                mutasiType = filterType
                                if (filterStart.isNotBlank()) mutasiStart = filterStart
                                if (filterEnd.isNotBlank()) mutasiEnd = filterEnd
                                showMutasiDialog = true
                            }
                        )
                        UkiyoButton(
                            text = "+ Catat",
                            enabled = wallets.isNotEmpty(),
                            onClick = {
                                editingTx = null
                                formType = "expense"
                                formWallet = wallets.firstOrNull()?.id ?: ""
                                formTargetWallet = ""
                                formCategory = ""
                                formBudget = ""
                                formAmount = ""
                                formDate = todayIso()
                                formDesc = ""
                                donorBudgetId = ""
                                showDialog = true
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari deskripsi...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .background(if (showFilters || activeFilterCount > 0) Prussian else WashiLight, RoundedCornerShape(8.dp))
                            .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                            .clickable { showFilters = !showFilters }
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Tune, contentDescription = "Filter", tint = if (showFilters || activeFilterCount > 0) Washi else Sumi, modifier = Modifier.size(15.dp))
                            Text(
                                if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showFilters || activeFilterCount > 0) Washi else Sumi
                            )
                        }
                    }
                }

                if (showFilters) {
                    UkiyoCard(contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val typeOpts = listOf(
                                    "" to "Semua Tipe",
                                    "expense" to "Pengeluaran",
                                    "income" to "Pendapatan",
                                    "transfer" to "Transfer",
                                    "debt_in" to "Hutang (+)",
                                    "debt_out" to "Hutang (-)"
                                )
                                UkiyoDropdownField(
                                    label = "Tipe",
                                    selectedText = typeOpts.firstOrNull { it.first == filterType }?.second ?: "Semua Tipe",
                                    items = typeOpts,
                                    itemLabel = { it.second },
                                    onSelect = { filterType = it.first },
                                    modifier = Modifier.weight(1f)
                                )
                                val walOpts = listOf("" to "Semua Dompet") + wallets.map { it.id to it.name }
                                UkiyoDropdownField(
                                    label = "Dompet",
                                    selectedText = walOpts.firstOrNull { it.first == filterWallet }?.second ?: "Semua Dompet",
                                    items = walOpts,
                                    itemLabel = { it.second },
                                    onSelect = { filterWallet = it.first },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UkiyoDateField("Dari Tanggal", filterStart, onDateSelected = { filterStart = it }, modifier = Modifier.weight(1f))
                                UkiyoDateField("Sampai Tanggal", filterEnd, onDateSelected = { filterEnd = it }, modifier = Modifier.weight(1f))
                            }
                            if (activeFilterCount > 0) {
                                Text(
                                    "Reset Filter",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Vermilion,
                                    modifier = Modifier.align(Alignment.End).clickable {
                                        filterType = ""; filterWallet = ""; filterStart = ""; filterEnd = ""
                                    }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 2.dp, color = Sumi)
            }
        }

        if (visibleList.isEmpty()) {
            item {
                UkiyoCard {
                    Text(
                        if (wallets.isEmpty()) "Tambahkan dompet dulu sebelum mencatat transaksi."
                        else "Belum ada transaksi yang sesuai filter.",
                        fontSize = 13.sp,
                        color = IndigoInk
                    )
                }
            }
        } else {
            items(visibleList, key = { it.id }) { tx ->
                val wName = walletMap[tx.wallet]?.name ?: "-"
                val cName = tx.category?.let { categoryMap[it]?.name } ?: "-"
                val amtColor = when (tx.transactionType) {
                    "income", "debt_in" -> Prussian
                    "transfer" -> Ochre
                    else -> Vermilion
                }
                val prefix = when (tx.transactionType) {
                    "income", "debt_in" -> "+"
                    "expense", "debt_out" -> "-"
                    else -> ""
                }
                val subMeta = when (tx.transactionType) {
                    "transfer" -> "${tx.date} • $wName"
                    "debt_in", "debt_out" -> "${tx.date} • $wName • Hutang/Piutang"
                    else -> "${tx.date} • $wName • $cName"
                }
                UkiyoCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tx.description.ifBlank { tx.transactionType },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Sumi,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                subMeta,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = IndigoInk
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "$prefix${formatIdr(tx.amount)}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = amtColor
                            )
                            IconButton(onClick = {
                                editingTx = tx
                                formType = tx.transactionType
                                formWallet = tx.wallet
                                formTargetWallet = tx.targetWallet ?: ""
                                formCategory = tx.category ?: ""
                                formBudget = tx.budget ?: ""
                                formAmount = tx.amount.toLong().toString()
                                formDate = tx.date
                                formDesc = tx.description
                                donorBudgetId = ""
                                showDialog = true
                            }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndigoInk, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { deleteConfirmTx = tx }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Vermilion, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            if (filtered.size > visibleList.size) {
                item {
                    UkiyoCard(contentPadding = PaddingValues(12.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Menampilkan 30 transaksi terbaru dari ${filtered.size}. Lihat transaksi lainnya melalui Mutasi.",
                                fontSize = 12.sp,
                                color = IndigoInk
                            )
                            UkiyoButton(
                                text = "Buka Mutasi",
                                containerColor = Prussian,
                                onClick = {
                                    mutasiStatus = ""
                                    mutasiWallet = filterWallet
                                    mutasiType = filterType
                                    if (filterStart.isNotBlank()) mutasiStart = filterStart
                                    if (filterEnd.isNotBlank()) mutasiEnd = filterEnd
                                    showMutasiDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = WashiLight,
            title = { Text(if (editingTx == null) "Catat Transaksi" else "Edit Transaksi", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val types = listOf("expense" to "Pengeluaran", "income" to "Pendapatan", "transfer" to "Transfer")
                    UkiyoDropdownField(
                        label = "Tipe",
                        selectedText = types.firstOrNull { it.first == formType }?.second ?: "Pengeluaran",
                        items = types,
                        itemLabel = { it.second },
                        onSelect = { formType = it.first }
                    )
                    UkiyoDropdownField(
                        label = "Dompet Sumber",
                        selectedText = wallets.firstOrNull { it.id == formWallet }?.name ?: "-",
                        items = wallets,
                        itemLabel = { it.name },
                        onSelect = { formWallet = it.id }
                    )
                    if (formType == "transfer") {
                        UkiyoDropdownField(
                            label = "Dompet Tujuan",
                            selectedText = wallets.firstOrNull { it.id == formTargetWallet }?.name ?: "Pilih dompet",
                            items = wallets.filter { it.id != formWallet },
                            itemLabel = { it.name },
                            onSelect = { formTargetWallet = it.id }
                        )
                    } else {
                        val catOpts = listOf("" to "Tanpa Kategori") + categories.map { it.id to "${it.name} (${it.categoryType})" }
                        UkiyoDropdownField(
                            label = "Kategori",
                            selectedText = catOpts.firstOrNull { it.first == formCategory }?.second ?: "Tanpa Kategori",
                            items = catOpts,
                            itemLabel = { it.second },
                            onSelect = { formCategory = it.first }
                        )
                    }
                    if (formType == "expense" && matchingBudgets.isNotEmpty()) {
                        val budOpts = listOf("" to "Otomatis (sesuai kategori & dompet)") + matchingBudgets.map {
                            it.budget.id to "${it.budget.name} (${it.walletName} • Sisa ${formatIdr(it.remainingAmount)})"
                        }
                        UkiyoDropdownField(
                            label = "Anggaran (Opsional)",
                            selectedText = budOpts.firstOrNull { it.first == formBudget }?.second ?: "Otomatis (sesuai kategori & dompet)",
                            items = budOpts,
                            itemLabel = { it.second },
                            onSelect = { formBudget = it.first }
                        )
                    }
                    OutlinedTextField(
                        value = formAmount,
                        onValueChange = { formAmount = it },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    if (excessAmount > 0.0 && activeTargetBudget != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFDE8E2), RoundedCornerShape(8.dp))
                                .border(1.dp, Vermilion, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Vermilion, modifier = Modifier.size(16.dp))
                                Text(
                                    "Pengeluaran melebihi sisa anggaran ${activeTargetBudget.budget.name} sebesar ${formatIdr(excessAmount)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Sumi
                                )
                            }
                            if (donorBudgets.isNotEmpty()) {
                                val donorOpts = listOf("" to "Biarkan tetap melebihi batas") + donorBudgets.map {
                                    it.budget.id to "${it.categoryName} • ${it.walletName} (Sisa ${formatIdr(it.remainingAmount)})"
                                }
                                UkiyoDropdownField(
                                    label = "Tutup kekurangan dari anggaran lain (Opsional)",
                                    selectedText = donorOpts.firstOrNull { it.first == donorBudgetId }?.second ?: "Biarkan tetap melebihi batas",
                                    items = donorOpts,
                                    itemLabel = { it.second },
                                    onSelect = { donorBudgetId = it.first }
                                )
                            }
                        }
                    }
                    UkiyoDateField("Tanggal", formDate, onDateSelected = { formDate = it })
                    OutlinedTextField(
                        value = formDesc,
                        onValueChange = { formDesc = it },
                        label = { Text("Deskripsi") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                UkiyoButton(text = "Simpan", onClick = {
                    val amt = formAmount.toDoubleOrNull() ?: 0.0
                    if (formWallet.isNotBlank() && amt > 0.0 && (formType != "transfer" || formTargetWallet.isNotBlank())) {
                        vm.saveTransactionWithSplit(
                            transactionType = formType,
                            amount = amt,
                            date = formDate,
                            description = formDesc,
                            wallet = formWallet,
                            targetWallet = formTargetWallet.takeIf { it.isNotBlank() },
                            category = formCategory.takeIf { it.isNotBlank() },
                            budgetId = formBudget.takeIf { it.isNotBlank() },
                            targetBudget = activeTargetBudget,
                            donorBudgetId = donorBudgetId.takeIf { it.isNotBlank() },
                            existingId = editingTx?.id
                        )
                        showDialog = false
                    }
                })
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { showDialog = false })
            }
        )
    }

    if (showMutasiDialog) {
        AlertDialog(
            onDismissRequest = { showMutasiDialog = false },
            containerColor = WashiLight,
            title = { Text("Cetak Mutasi Transaksi", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val walOpts = listOf("" to "Semua Dompet") + wallets.map { it.id to it.name }
                    UkiyoDropdownField(
                        label = "Dompet",
                        selectedText = walOpts.firstOrNull { it.first == mutasiWallet }?.second ?: "Semua Dompet",
                        items = walOpts,
                        itemLabel = { it.second },
                        onSelect = { mutasiWallet = it.first }
                    )
                    val typeOpts = listOf("" to "Semua Tipe", "expense" to "Pengeluaran", "income" to "Pendapatan", "transfer" to "Transfer")
                    UkiyoDropdownField(
                        label = "Tipe",
                        selectedText = typeOpts.firstOrNull { it.first == mutasiType }?.second ?: "Semua Tipe",
                        items = typeOpts,
                        itemLabel = { it.second },
                        onSelect = { mutasiType = it.first }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UkiyoDateField("Dari Tanggal", mutasiStart, onDateSelected = { mutasiStart = it }, modifier = Modifier.weight(1f))
                        UkiyoDateField("Sampai Tanggal", mutasiEnd, onDateSelected = { mutasiEnd = it }, modifier = Modifier.weight(1f))
                    }
                    Text(
                        "Ditemukan ${mutasiFiltered.size} transaksi pada rentang ini.",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Prussian
                    )
                    if (mutasiStatus.isNotBlank()) {
                        Text(mutasiStatus, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Vermilion)
                    }
                }
            },
            confirmButton = {
                UkiyoButton(
                    text = "Simpan PDF",
                    containerColor = Prussian,
                    onClick = { pdfLauncher.launch("mutasi-kasanara-${mutasiStart.ifBlank { "all" }}-${mutasiEnd.ifBlank { "now" }}.pdf") }
                )
            },
            dismissButton = {
                UkiyoButton(text = "Tutup", containerColor = Washi, contentColor = Sumi, onClick = { showMutasiDialog = false })
            }
        )
    }

    deleteConfirmTx?.let { target ->
        val label = target.description.ifBlank { "Transaksi ${target.date}" }
        UkiyoConfirmDialog(
            title = "Hapus Transaksi?",
            message = "Transaksi \"$label\" sebesar ${formatIdr(target.amount)} akan dihapus dan saldo dompet akan disesuaikan.",
            onDismiss = { deleteConfirmTx = null },
            onConfirm = {
                vm.deleteTransaction(target.id)
                deleteConfirmTx = null
            }
        )
    }

    if (showRecurringDialog) {
        val freqLabels = listOf(
            "monthly" to "Bulanan",
            "weekly" to "Mingguan",
            "biweekly" to "2 Mingguan",
            "yearly" to "Tahunan"
        )
        AlertDialog(
            onDismissRequest = { showRecurringDialog = false },
            containerColor = WashiLight,
            title = { Text("Transaksi Rutin Otomatis", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Otomatis mencatat gaji atau transaksi rutin saat tanggalnya tiba.", fontSize = 11.sp, color = IndigoInk)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("income" to "Pemasukan", "expense" to "Pengeluaran").forEach { (k, label) ->
                            val active = rType == k
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (active) Prussian else Washi, RoundedCornerShape(6.dp))
                                    .border(1.5.dp, Sumi, RoundedCornerShape(6.dp))
                                    .clickable { rType = k; rCategory = "" }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) Washi else Sumi)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = rAmount,
                        onValueChange = { rAmount = it },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = rDesc,
                        onValueChange = { rDesc = it },
                        label = { Text("Keterangan (mis. Gaji Bulanan)") },
                        singleLine = true
                    )
                    UkiyoDropdownField(
                        label = "Dompet",
                        selectedText = walletMap[rWallet]?.name ?: "Pilih dompet",
                        items = wallets,
                        itemLabel = { it.name },
                        onSelect = { rWallet = it.id }
                    )
                    val cats = categories.filter { it.categoryType == rType }
                    if (cats.isNotEmpty()) {
                        UkiyoDropdownField(
                            label = "Kategori",
                            selectedText = categoryMap[rCategory]?.name ?: "Tanpa kategori",
                            items = cats,
                            itemLabel = { it.name },
                            onSelect = { rCategory = it.id }
                        )
                    }
                    UkiyoDropdownField(
                        label = "Frekuensi",
                        selectedText = freqLabels.firstOrNull { it.first == rFreq }?.second ?: "Bulanan",
                        items = freqLabels,
                        itemLabel = { it.second },
                        onSelect = { rFreq = it.first }
                    )
                    UkiyoDateField("Tanggal Mulai / Berikutnya", rNextDate, onDateSelected = { rNextDate = it })
                    UkiyoButton(
                        text = "+ Tambah Jadwal Rutin",
                        enabled = (rAmount.toDoubleOrNull() ?: 0.0) > 0 && rWallet.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val amt = rAmount.toDoubleOrNull() ?: 0.0
                            if (amt > 0 && rWallet.isNotBlank()) {
                                vm.saveRecurringRule(rType, amt, rDesc, rWallet, rCategory, rFreq, rNextDate)
                                rAmount = ""
                                rDesc = ""
                            }
                        }
                    )

                    if (recurringRules.isNotEmpty()) {
                        HorizontalDivider(color = Sumi.copy(alpha = 0.3f))
                        Text("Jadwal Tersimpan (${recurringRules.size})", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Sumi)
                        recurringRules.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Washi, RoundedCornerShape(6.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        rule.description.ifBlank { if (rule.transactionType == "income") "Pemasukan Rutin" else "Pengeluaran Rutin" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Sumi
                                    )
                                    Text(
                                        "${formatIdr(rule.amount)} • ${freqLabels.firstOrNull { it.first == rule.frequency }?.second ?: rule.frequency} • Berikutnya ${rule.nextDate}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = IndigoInk
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        if (rule.isActive) "Aktif" else "Jeda",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Washi,
                                        modifier = Modifier
                                            .background(if (rule.isActive) Prussian else IndigoInk, RoundedCornerShape(4.dp))
                                            .clickable { vm.toggleRecurringRule(rule) }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                    IconButton(onClick = { deleteConfirmRule = rule }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Vermilion, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                UkiyoButton(text = "Tutup", containerColor = Prussian, onClick = { showRecurringDialog = false })
            }
        )
    }

    deleteConfirmRule?.let { target ->
        UkiyoConfirmDialog(
            title = "Hapus Jadwal Rutin?",
            message = "Jadwal rutin \"${target.description.ifBlank { "Transaksi Rutin" }}\" (${formatIdr(target.amount)}) akan dihapus.",
            onDismiss = { deleteConfirmRule = null },
            onConfirm = {
                vm.deleteRecurringRule(target.id)
                deleteConfirmRule = null
            }
        )
    }
}
