package com.kasanara.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.repository.BudgetProgress
import com.kasanara.app.ui.KasanaraViewModel
import com.kasanara.app.ui.components.UkiyoButton
import com.kasanara.app.ui.components.UkiyoCard
import com.kasanara.app.ui.components.UkiyoConfirmDialog
import com.kasanara.app.ui.components.UkiyoDateField
import com.kasanara.app.ui.components.UkiyoDropdownField
import com.kasanara.app.ui.components.UkiyoProgressBar
import com.kasanara.app.ui.components.UkiyoSegmentedTabs
import com.kasanara.app.ui.components.formatIdr
import com.kasanara.app.ui.components.parseHexColor
import com.kasanara.app.ui.components.todayIso
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsScreen(
    vm: KasanaraViewModel,
    initialTab: String = "budgets",
    onRequestNotificationPermission: () -> Unit = {}
) {
    var activeSection by remember(initialTab) { mutableStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi)
    ) {
        UkiyoSegmentedTabs(
            options = listOf("budgets" to "Anggaran", "bills" to "Tagihan"),
            selected = activeSection,
            onSelect = { activeSection = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        if (activeSection == "bills") {
            BillsScreen(vm = vm, onRequestNotificationPermission = onRequestNotificationPermission)
        } else {
            BudgetsContent(vm = vm)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetsContent(vm: KasanaraViewModel) {
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val groupedBudgets by vm.groupedBudgets.collectAsStateWithLifecycle()
    val today = remember { todayIso() }
    var showExpired by remember { mutableStateOf(true) }
    var deleteConfirmCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteConfirmBudget by remember { mutableStateOf<BudgetProgress?>(null) }

    val expiredCount = remember(groupedBudgets, today) {
        groupedBudgets.count { g ->
            val maxEnd = g.items.mapNotNull { it.budget.endDate.takeIf(String::isNotBlank) }.maxOrNull()
            !maxEnd.isNullOrBlank() && maxEnd < today
        }
    }
    val visibleBudgets = remember(groupedBudgets, showExpired, today) {
        if (showExpired) groupedBudgets else groupedBudgets.filter { g ->
            val maxEnd = g.items.mapNotNull { it.budget.endDate.takeIf(String::isNotBlank) }.maxOrNull()
            maxEnd.isNullOrBlank() || maxEnd >= today
        }
    }

    var showCatDialog by remember { mutableStateOf(false) }
    var catName by remember { mutableStateOf("") }
    var catType by remember { mutableStateOf("expense") }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var bMode by remember { mutableStateOf("multi") } // multi | all
    var bName by remember { mutableStateOf("") }
    var bCategory by remember { mutableStateOf("") }
    var bWallet by remember { mutableStateOf("") }
    var bLimit by remember { mutableStateOf("") }
    var bStart by remember { mutableStateOf(todayIso().take(8) + "01") }
    var bEnd by remember { mutableStateOf(todayIso()) }
    val selectedWallets = remember { mutableStateMapOf<String, Boolean>() }
    val walletAmounts = remember { mutableStateMapOf<String, String>() }

    fun openNewBudget(presetCat: String = "") {
        editingBudget = null
        bMode = if (wallets.isNotEmpty()) "multi" else "all"
        val cat = categories.firstOrNull { it.id == presetCat }
        bName = if (cat != null) "Anggaran ${cat.name}" else ""
        bCategory = presetCat
        bWallet = ""
        bLimit = ""
        bStart = todayIso().take(8) + "01"
        bEnd = todayIso()
        selectedWallets.clear()
        walletAmounts.clear()
        showBudgetDialog = true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Kategori & Anggaran", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Sumi)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UkiyoButton(
                        text = "+ Kategori",
                        containerColor = WashiLight,
                        contentColor = Sumi,
                        onClick = {
                            catName = ""
                            catType = "expense"
                            showCatDialog = true
                        }
                    )
                    UkiyoButton(
                        text = "+ Anggaran",
                        enabled = categories.isNotEmpty(),
                        onClick = { openNewBudget() }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(thickness = 2.dp, color = Sumi)
        }

        item {
            UkiyoCard {
                Text("Daftar Kategori", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Sumi)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { c ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Washi, RoundedCornerShape(6.dp))
                                .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(parseHexColor(c.color), RoundedCornerShape(2.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(c.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Sumi)
                            Spacer(Modifier.width(2.dp))
                            Box(
                                modifier = Modifier
                                    .clickable { deleteConfirmCategory = c }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Hapus",
                                    tint = IndigoInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (expiredCount > 0) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Semua (${groupedBudgets.size})",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showExpired) Washi else Sumi,
                        modifier = Modifier
                            .background(if (showExpired) Prussian else WashiLight, RoundedCornerShape(6.dp))
                            .border(1.5.dp, Sumi, RoundedCornerShape(6.dp))
                            .clickable { showExpired = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    Text(
                        "Aktif (${groupedBudgets.size - expiredCount})",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!showExpired) Washi else Sumi,
                        modifier = Modifier
                            .background(if (!showExpired) Prussian else WashiLight, RoundedCornerShape(6.dp))
                            .border(1.5.dp, Sumi, RoundedCornerShape(6.dp))
                            .clickable { showExpired = false }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (visibleBudgets.isEmpty()) {
            item {
                UkiyoCard {
                    Text(
                        if (groupedBudgets.isEmpty()) "Belum ada anggaran. Ketuk + Anggaran untuk memulai."
                        else "Tidak ada anggaran aktif saat ini. Ketuk Semua untuk melihat anggaran yang sudah berakhir.",
                        fontSize = 13.sp,
                        color = IndigoInk
                    )
                }
            }
        } else {
            items(visibleBudgets, key = { it.categoryId }) { g ->
                val groupEndDate = g.items.mapNotNull { it.budget.endDate.takeIf(String::isNotBlank) }.maxOrNull()
                val isGroupExpired = !groupEndDate.isNullOrBlank() && groupEndDate < today
                UkiyoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(parseHexColor(g.categoryColor), RoundedCornerShape(3.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(3.dp))
                            )
                            Text(g.categoryName, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Sumi)
                            Text(
                                if (g.hasGlobal) "Semua Dompet" else "${g.items.size} Dompet",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = IndigoInk,
                                modifier = Modifier
                                    .background(Washi, RoundedCornerShape(4.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            if (isGroupExpired) {
                                Text(
                                    "Berakhir",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Washi,
                                    modifier = Modifier
                                        .background(Vermilion, RoundedCornerShape(4.dp))
                                        .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isGroupExpired) {
                                Text(
                                    "Perpanjang",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Washi,
                                    modifier = Modifier
                                        .background(Prussian, RoundedCornerShape(6.dp))
                                        .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                                        .clickable { vm.renewBudgets(g.items.map { it.budget }) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                "+ Dompet",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Prussian,
                                modifier = Modifier
                                    .background(Washi, RoundedCornerShape(6.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                                    .clickable { openNewBudget(g.categoryId) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Terpakai", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = IndigoInk)
                            Text(formatIdr(g.totalSpent), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = IndigoInk, maxLines = 1)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (g.totalRemaining < 0) "Melebihi" else "Sisa", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = IndigoInk)
                            Text(
                                formatIdr(abs(g.totalRemaining)),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (g.totalRemaining < 0) Vermilion else Prussian,
                                maxLines = 1
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Batas", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = IndigoInk)
                            Text(formatIdr(g.totalLimit), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Sumi, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    UkiyoProgressBar(g.totalPercentage)
                    if (!groupEndDate.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (isGroupExpired) "Berakhir pada: $groupEndDate" else "Berakhir: $groupEndDate",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = if (isGroupExpired) FontWeight.Bold else FontWeight.Normal,
                            color = if (isGroupExpired) Vermilion else IndigoInk
                        )
                    }

                    if (g.unallocatedSpent > 0) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFDE8E2), RoundedCornerShape(6.dp))
                                .border(1.dp, Vermilion, RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Vermilion, modifier = Modifier.size(16.dp))
                            Text(
                                "Ada pengeluaran ${formatIdr(g.unallocatedSpent)} di luar dompet anggaran (${g.unallocatedWallets.joinToString(", ")})",
                                fontSize = 11.sp,
                                color = Sumi
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        g.items.forEach { b ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Washi, RoundedCornerShape(6.dp))
                                    .border(1.dp, Sumi.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val isItemExpired = b.budget.endDate.isNotBlank() && b.budget.endDate < today
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("${b.walletName} • ${b.budget.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Sumi)
                                            if (isItemExpired) {
                                                Text(
                                                    "Berakhir",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Washi,
                                                    modifier = Modifier
                                                        .background(Vermilion, RoundedCornerShape(4.dp))
                                                        .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        if (b.budget.endDate.isNotBlank()) {
                                            Text(
                                                "Berakhir: ${b.budget.endDate}",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = if (isItemExpired) Vermilion else IndigoInk
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(onClick = {
                                            editingBudget = b.budget
                                            bName = b.budget.name
                                            bCategory = b.budget.category
                                            bWallet = b.budget.wallet ?: ""
                                            bLimit = b.budget.amountLimit.toLong().toString()
                                            bStart = b.budget.startDate
                                            bEnd = b.budget.endDate
                                            showBudgetDialog = true
                                        }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndigoInk, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { deleteConfirmBudget = b }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Vermilion, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${formatIdr(b.spentAmount)} / ${formatIdr(b.budget.amountLimit)}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                                    Text(
                                        "${if (b.remainingAmount < 0) "Melebihi" else "Sisa"} ${formatIdr(abs(b.remainingAmount))}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (b.remainingAmount < 0) Vermilion else Prussian
                                    )
                                }
                                UkiyoProgressBar(b.usagePercentage, height = 7.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCatDialog) {
        val dupExists = catName.trim().isNotEmpty() && categories.any {
            it.name.trim().equals(catName.trim(), ignoreCase = true) && it.categoryType == catType
        }
        AlertDialog(
            onDismissRequest = { showCatDialog = false },
            containerColor = WashiLight,
            title = { Text("Tambah Kategori", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Nama Kategori") },
                        singleLine = true,
                        isError = dupExists
                    )
                    if (dupExists) {
                        Text(
                            "Kategori dengan nama dan tipe ini sudah ada.",
                            fontSize = 11.sp,
                            color = Vermilion
                        )
                    }
                    val opts = listOf("expense" to "Pengeluaran", "income" to "Pendapatan")
                    UkiyoDropdownField(
                        label = "Tipe",
                        selectedText = opts.firstOrNull { it.first == catType }?.second ?: "Pengeluaran",
                        items = opts,
                        itemLabel = { it.second },
                        onSelect = { catType = it.first }
                    )
                }
            },
            confirmButton = {
                UkiyoButton(
                    text = "Simpan",
                    enabled = catName.trim().isNotEmpty() && !dupExists,
                    onClick = {
                        val trimmed = catName.trim()
                        if (trimmed.isNotEmpty() && !dupExists) {
                            showCatDialog = false
                            vm.saveCategory(trimmed, catType, if (catType == "income") "#003153" else "#E85D35")
                        }
                    }
                )
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { showCatDialog = false })
            }
        )
    }

    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            containerColor = WashiLight,
            title = { Text(if (editingBudget == null) "Tambah Anggaran" else "Edit Anggaran", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UkiyoDropdownField(
                        label = "Kategori",
                        selectedText = categories.firstOrNull { it.id == bCategory }?.name ?: "Pilih kategori",
                        items = categories,
                        itemLabel = { it.name },
                        onSelect = { bCategory = it.id }
                    )
                    OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("Nama Anggaran (Opsional)") }, singleLine = true)

                    if (editingBudget == null && wallets.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UkiyoButton(
                                text = "Per Dompet",
                                containerColor = if (bMode == "multi") Prussian else Washi,
                                contentColor = if (bMode == "multi") Washi else Sumi,
                                modifier = Modifier.weight(1f),
                                onClick = { bMode = "multi" }
                            )
                            UkiyoButton(
                                text = "Semua Dompet",
                                containerColor = if (bMode == "all") Prussian else Washi,
                                contentColor = if (bMode == "all") Washi else Sumi,
                                modifier = Modifier.weight(1f),
                                onClick = { bMode = "all" }
                            )
                        }
                    }

                    if (editingBudget == null && bMode == "multi" && wallets.isNotEmpty()) {
                        wallets.forEach { w ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Washi, RoundedCornerShape(6.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        checked = selectedWallets[w.id] == true,
                                        onCheckedChange = { selectedWallets[w.id] = it }
                                    )
                                    Text(w.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Sumi)
                                }
                                if (selectedWallets[w.id] == true) {
                                    OutlinedTextField(
                                        value = walletAmounts[w.id] ?: "",
                                        onValueChange = { walletAmounts[w.id] = it },
                                        placeholder = { Text("Rp", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.width(110.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        val walOpts = listOf("" to "Semua Dompet") + wallets.map { it.id to it.name }
                        UkiyoDropdownField(
                            label = "Dompet",
                            selectedText = walOpts.firstOrNull { it.first == bWallet }?.second ?: "Semua Dompet",
                            items = walOpts,
                            itemLabel = { it.second },
                            onSelect = { bWallet = it.first }
                        )
                        OutlinedTextField(
                            value = bLimit,
                            onValueChange = { bLimit = it },
                            label = { Text("Batas Anggaran (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UkiyoDateField("Mulai", bStart, onDateSelected = { bStart = it }, modifier = Modifier.weight(1f))
                        UkiyoDateField("Selesai", bEnd, onDateSelected = { bEnd = it }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                UkiyoButton(text = "Simpan", onClick = {
                    if (bCategory.isBlank()) return@UkiyoButton
                    if (editingBudget != null || bMode == "all") {
                        val lim = bLimit.toDoubleOrNull() ?: 0.0
                        if (lim > 0) {
                            showBudgetDialog = false
                            vm.saveBudget(bName.ifBlank { "Anggaran" }, bCategory, bWallet.takeIf { it.isNotBlank() }, lim, "monthly", bStart, bEnd, editingBudget?.id)
                        }
                    } else {
                        val allocs = wallets.mapNotNull { w ->
                            if (selectedWallets[w.id] == true) {
                                val amt = walletAmounts[w.id]?.toDoubleOrNull() ?: 0.0
                                if (amt > 0) w.id to amt else null
                            } else null
                        }
                        if (allocs.isNotEmpty()) {
                            showBudgetDialog = false
                            vm.saveMultiWalletBudgets(bName, bCategory, "monthly", bStart, bEnd, allocs)
                        }
                    }
                })
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { showBudgetDialog = false })
            }
        )
    }

    deleteConfirmCategory?.let { target ->
        UkiyoConfirmDialog(
            title = "Hapus Kategori?",
            message = "Kategori \"${target.name}\" akan dihapus dari daftar kategori.",
            onDismiss = { deleteConfirmCategory = null },
            onConfirm = {
                vm.deleteCategory(target.id)
                deleteConfirmCategory = null
            }
        )
    }

    deleteConfirmBudget?.let { target ->
        UkiyoConfirmDialog(
            title = "Hapus Anggaran?",
            message = "Anggaran \"${target.budget.name}\" (${target.walletName} • ${formatIdr(target.budget.amountLimit)}) akan dihapus.",
            onDismiss = { deleteConfirmBudget = null },
            onConfirm = {
                vm.deleteBudget(target.budget.id)
                deleteConfirmBudget = null
            }
        )
    }
}
