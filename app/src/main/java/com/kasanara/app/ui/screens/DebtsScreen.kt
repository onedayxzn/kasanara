package com.kasanara.app.ui.screens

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
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasanara.app.data.db.DebtEntity
import com.kasanara.app.data.repository.DebtItemView
import com.kasanara.app.ui.KasanaraViewModel
import com.kasanara.app.ui.components.UkiyoButton
import com.kasanara.app.ui.components.UkiyoCard
import com.kasanara.app.ui.components.UkiyoDateField
import com.kasanara.app.ui.components.UkiyoDropdownField
import com.kasanara.app.ui.components.UkiyoProgressBar
import com.kasanara.app.ui.components.formatIdr
import com.kasanara.app.ui.components.todayIso
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Ochre
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight
import kotlin.math.abs

@Composable
fun DebtsScreen(vm: KasanaraViewModel) {
    val debtViews by vm.debtViews.collectAsStateWithLifecycle()
    val debtSummary by vm.debtSummary.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val walletMap = remember(wallets) { wallets.associateBy { it.id } }

    var filterType by remember { mutableStateOf("all") } // all | payable | receivable
    var showPaid by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var showDebtDialog by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var dType by remember { mutableStateOf("payable") }
    var dPerson by remember { mutableStateOf("") }
    var dTitle by remember { mutableStateOf("") }
    var dAmount by remember { mutableStateOf("") }
    var dDate by remember { mutableStateOf(todayIso()) }
    var dDueDate by remember { mutableStateOf("") }
    var dAffectWallet by remember { mutableStateOf(false) }
    var dWallet by remember { mutableStateOf("") }
    var dIsInstallment by remember { mutableStateOf(false) }
    var dInstallmentFreq by remember { mutableStateOf("monthly") }
    var dInstallmentCount by remember { mutableStateOf("3") }
    var dNotes by remember { mutableStateOf("") }

    val installmentFreqOpts = listOf(
        "weekly" to "Per Minggu",
        "biweekly" to "Per 2 Minggu",
        "monthly" to "Per Bulan"
    )

    var paymentTarget by remember { mutableStateOf<DebtItemView?>(null) }
    var pAmount by remember { mutableStateOf("") }
    var pDate by remember { mutableStateOf(todayIso()) }
    var pAffectWallet by remember { mutableStateOf(true) }
    var pWallet by remember { mutableStateOf("") }
    var pNotes by remember { mutableStateOf("") }

    var historyTarget by remember { mutableStateOf<DebtItemView?>(null) }
    var deleteConfirmDebt by remember { mutableStateOf<DebtEntity?>(null) }

    val filtered = remember(debtViews, filterType, showPaid, searchQuery) {
        debtViews.filter { item ->
            if (!showPaid && item.debt.status == "paid") return@filter false
            if (filterType != "all" && item.debt.debtType != filterType) return@filter false
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim()
                val hit = item.debt.personName.contains(q, ignoreCase = true) ||
                    item.debt.title.contains(q, ignoreCase = true)
                if (!hit) return@filter false
            }
            true
        }
    }

    val syncedHistoryTarget = historyTarget?.let { target ->
        debtViews.firstOrNull { it.debt.id == target.debt.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hutang & Piutang", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Sumi)
                        Text(
                            "${debtSummary.activePayableCount} hutang keluar • ${debtSummary.activeReceivableCount} piutang",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = IndigoInk
                        )
                    }
                    UkiyoButton(
                        text = "+ Catat",
                        onClick = {
                            editingDebt = null
                            dType = if (filterType == "receivable") "receivable" else "payable"
                            dPerson = ""
                            dTitle = ""
                            dAmount = ""
                            dDate = todayIso()
                            dDueDate = ""
                            dAffectWallet = wallets.isNotEmpty()
                            dWallet = wallets.firstOrNull()?.id ?: ""
                            dIsInstallment = false
                            dInstallmentFreq = "monthly"
                            dInstallmentCount = "3"
                            dNotes = ""
                            showDebtDialog = true
                        }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UkiyoCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                        Text("HUTANG KELUAR", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatIdr(debtSummary.totalPayableRemaining),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Vermilion
                        )
                        Text("Yang harus dibayar", fontSize = 10.sp, color = IndigoInk)
                    }
                    UkiyoCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                        Text("PIUTANG (MASUK)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatIdr(debtSummary.totalReceivableRemaining),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Prussian
                        )
                        Text("Uang di orang lain", fontSize = 10.sp, color = IndigoInk)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "Semua", "payable" to "Keluar", "receivable" to "Piutang").forEach { (key, label) ->
                        val active = filterType == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) Prussian else WashiLight, RoundedCornerShape(6.dp))
                                .border(1.5.dp, Sumi, RoundedCornerShape(6.dp))
                                .clickable { filterType = key }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Washi else Sumi
                            )
                        }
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
                        placeholder = { Text("Cari nama / keperluan...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .background(if (showPaid) Prussian else WashiLight, RoundedCornerShape(8.dp))
                            .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                            .clickable { showPaid = !showPaid }
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Text(
                            if (showPaid) "Semua" else "Aktif",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showPaid) Washi else Sumi
                        )
                    }
                }

                HorizontalDivider(thickness = 2.dp, color = Sumi)
            }
        }

        if (filtered.isEmpty()) {
            item {
                UkiyoCard {
                    Text(
                        if (debtViews.isEmpty()) "Belum ada catatan hutang atau piutang. Ketuk + Catat untuk mulai mencatat."
                        else "Tidak ada catatan yang sesuai filter.",
                        fontSize = 13.sp,
                        color = IndigoInk
                    )
                }
            }
        } else {
            items(filtered, key = { it.debt.id }) { item ->
                val d = item.debt
                val isPayable = d.debtType == "payable"
                val typeLabel = if (isPayable) "Hutang Keluar" else "Piutang"
                val accent = if (isPayable) Vermilion else Prussian

                val statusText = when (item.urgency) {
                    "paid" -> "Lunas"
                    "overdue" -> "Telat ${abs(item.daysLeft ?: 0)} hr"
                    "due_today" -> "Hari Ini"
                    "due_soon" -> "${item.daysLeft} hr lagi"
                    else -> if (d.status == "partial") "Cicilan" else "Belum Lunas"
                }
                val statusBg = when (item.urgency) {
                    "paid" -> Color(0xFFDCEBE2)
                    "overdue", "due_today" -> Color(0xFFFDE8E2)
                    "due_soon" -> Color(0xFFF3DFBE)
                    else -> Washi
                }

                UkiyoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(accent, RoundedCornerShape(4.dp))
                                        .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(typeLabel, fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Washi)
                                }
                                Box(
                                    modifier = Modifier
                                        .background(statusBg, RoundedCornerShape(4.dp))
                                        .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(statusText, fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Sumi)
                                }
                                if (d.isInstallment) {
                                    val freqShort = when (d.installmentFrequency) {
                                        "weekly" -> "Mingguan"
                                        "biweekly" -> "2 Mgg"
                                        "monthly" -> "Bulanan"
                                        else -> "Cicilan"
                                    }
                                    val tenorText = if (d.installmentCount > 0) " ${item.paidInstallmentCount}/${d.installmentCount}" else ""
                                    Box(
                                        modifier = Modifier
                                            .background(WashiLight, RoundedCornerShape(4.dp))
                                            .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("$freqShort$tenorText", fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Prussian)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                d.personName,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Sumi,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (d.title.isNotBlank()) {
                                Text(d.title, fontSize = 12.sp, color = IndigoInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { historyTarget = item },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = "Riwayat", tint = Prussian, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    editingDebt = d
                                    dType = d.debtType
                                    dPerson = d.personName
                                    dTitle = d.title
                                    dAmount = d.totalAmount.toLong().toString()
                                    dDate = d.date.ifBlank { todayIso() }
                                    dDueDate = d.dueDate
                                    dAffectWallet = d.affectWallet
                                    dWallet = d.wallet.ifBlank { wallets.firstOrNull()?.id ?: "" }
                                    dIsInstallment = d.isInstallment
                                    dInstallmentFreq = d.installmentFrequency.takeIf { it != "none" } ?: "monthly"
                                    dInstallmentCount = if (d.installmentCount > 0) d.installmentCount.toString() else ""
                                    dNotes = d.notes
                                    showDebtDialog = true
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndigoInk, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { deleteConfirmDebt = d },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Vermilion, modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Terbayar ${formatIdr(d.paidAmount)} / ${formatIdr(d.totalAmount)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = IndigoInk
                        )
                        Text(
                            "Sisa ${formatIdr(item.remainingAmount)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (d.status == "paid") Prussian else accent
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    UkiyoProgressBar(percentage = item.progressPercent)
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val meta = buildString {
                            append("Catat: ${d.date}")
                            if (d.dueDate.isNotBlank()) append(" • Tempo: ${d.dueDate}")
                        }
                        Text(meta, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                        if (d.status != "paid") {
                            UkiyoButton(
                                text = if (isPayable) (if (d.isInstallment) "Bayar Cicilan" else "Bayar") else (if (d.isInstallment) "Terima Cicilan" else "Terima"),
                                containerColor = accent,
                                onClick = {
                                    paymentTarget = item
                                    pAmount = item.suggestedInstallmentAmount.toLong().toString()
                                    pDate = todayIso()
                                    pAffectWallet = wallets.isNotEmpty()
                                    pWallet = d.wallet.ifBlank { wallets.firstOrNull()?.id ?: "" }
                                    pNotes = ""
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDebtDialog) {
        AlertDialog(
            onDismissRequest = { showDebtDialog = false },
            containerColor = WashiLight,
            title = {
                Text(
                    if (editingDebt == null) "Catat Hutang / Piutang" else "Edit Catatan",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Sumi
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("payable" to "Hutang Keluar", "receivable" to "Piutang (Masuk)").forEach { (key, label) ->
                            val active = dType == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (active) (if (key == "payable") Vermilion else Prussian) else Washi, RoundedCornerShape(6.dp))
                                    .border(1.5.dp, Sumi, RoundedCornerShape(6.dp))
                                    .clickable { dType = key }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (active) Washi else Sumi)
                            }
                        }
                    }
                    OutlinedTextField(value = dPerson, onValueChange = { dPerson = it }, label = { Text("Nama Pihak / Orang") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dTitle, onValueChange = { dTitle = it }, label = { Text("Keperluan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = dAmount,
                        onValueChange = { dAmount = it },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    UkiyoDateField(label = "Tanggal Catat", value = dDate, onDateSelected = { dDate = it }, modifier = Modifier.fillMaxWidth())

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dIsInstallment = !dIsInstallment },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = dIsInstallment, onCheckedChange = { dIsInstallment = it })
                        Column {
                            Text("Skema Cicilan Berkala", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Sumi)
                            Text("Otomatis hitung nominal & geser jatuh tempo", fontSize = 10.sp, color = IndigoInk)
                        }
                    }
                    if (dIsInstallment) {
                        UkiyoDropdownField(
                            label = "Frekuensi Cicilan",
                            selectedText = installmentFreqOpts.firstOrNull { it.first == dInstallmentFreq }?.second ?: "Per Bulan",
                            items = installmentFreqOpts,
                            itemLabel = { it.second },
                            onSelect = { dInstallmentFreq = it.first }
                        )
                        OutlinedTextField(
                            value = dInstallmentCount,
                            onValueChange = { dInstallmentCount = it.filter(Char::isDigit) },
                            label = { Text("Jumlah Cicilan / Tenor (opsional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val estTotal = dAmount.toDoubleOrNull() ?: 0.0
                        val estCount = dInstallmentCount.toIntOrNull() ?: 0
                        if (estTotal > 0 && estCount > 0) {
                            val estAmt = kotlin.math.ceil(estTotal / estCount)
                            val unit = when (dInstallmentFreq) {
                                "weekly" -> "minggu"
                                "biweekly" -> "2 minggu"
                                else -> "bulan"
                            }
                            Text(
                                "Estimasi cicilan: ${formatIdr(estAmt)} / $unit",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Prussian
                            )
                        }
                    }

                    UkiyoDateField(label = if (dIsInstallment) "Jatuh Tempo Cicilan Pertama" else "Jatuh Tempo (opsional)", value = dDueDate, onDateSelected = { dDueDate = it }, modifier = Modifier.fillMaxWidth())

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = wallets.isNotEmpty()) { dAffectWallet = !dAffectWallet },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = dAffectWallet, onCheckedChange = { dAffectWallet = it }, enabled = wallets.isNotEmpty())
                        Column {
                            Text("Catat ke saldo dompet", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Sumi)
                            Text(
                                if (dType == "payable") "Saldo dompet bertambah (tidak masuk grafik pemasukan)"
                                else "Saldo dompet berkurang (tidak masuk grafik pengeluaran)",
                                fontSize = 10.sp,
                                color = IndigoInk
                            )
                        }
                    }
                    if (dAffectWallet && wallets.isNotEmpty()) {
                        UkiyoDropdownField(
                            label = "Dompet",
                            selectedText = wallets.firstOrNull { it.id == dWallet }?.name ?: "Pilih Dompet",
                            items = wallets,
                            itemLabel = { it.name },
                            onSelect = { dWallet = it.id }
                        )
                    }
                    OutlinedTextField(value = dNotes, onValueChange = { dNotes = it }, label = { Text("Catatan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { showDebtDialog = false })
            },
            confirmButton = {
                UkiyoButton(
                    text = "Simpan",
                    enabled = dPerson.isNotBlank() && (dAmount.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        vm.saveDebt(
                            debtType = dType,
                            personName = dPerson,
                            title = dTitle,
                            totalAmount = dAmount.toDoubleOrNull() ?: 0.0,
                            date = dDate.ifBlank { todayIso() },
                            dueDate = dDueDate,
                            wallet = if (dAffectWallet) dWallet else "",
                            affectWallet = dAffectWallet && dWallet.isNotBlank(),
                            isInstallment = dIsInstallment,
                            installmentFrequency = if (dIsInstallment) dInstallmentFreq else "none",
                            installmentCount = if (dIsInstallment) (dInstallmentCount.toIntOrNull() ?: 0) else 0,
                            notes = dNotes,
                            existingId = editingDebt?.id
                        )
                        showDebtDialog = false
                    }
                )
            }
        )
    }

    paymentTarget?.let { target ->
        val isPayable = target.debt.debtType == "payable"
        AlertDialog(
            onDismissRequest = { paymentTarget = null },
            containerColor = WashiLight,
            title = {
                Text(
                    if (isPayable) "Bayar Hutang" else "Terima Piutang",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Sumi
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${target.debt.personName} • Sisa ${formatIdr(target.remainingAmount)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = IndigoInk
                    )
                    OutlinedTextField(
                        value = pAmount,
                        onValueChange = { pAmount = it },
                        label = { Text("Nominal Pembayaran (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    UkiyoDateField(label = "Tanggal", value = pDate, onDateSelected = { pDate = it }, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = wallets.isNotEmpty()) { pAffectWallet = !pAffectWallet },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = pAffectWallet, onCheckedChange = { pAffectWallet = it }, enabled = wallets.isNotEmpty())
                        Text(
                            if (isPayable) "Potong dari saldo dompet" else "Masukkan ke saldo dompet",
                            fontSize = 12.sp,
                            color = Sumi
                        )
                    }
                    if (pAffectWallet && wallets.isNotEmpty()) {
                        UkiyoDropdownField(
                            label = "Dompet",
                            selectedText = wallets.firstOrNull { it.id == pWallet }?.name ?: "Pilih Dompet",
                            items = wallets,
                            itemLabel = { it.name },
                            onSelect = { pWallet = it.id }
                        )
                    }
                    OutlinedTextField(value = pNotes, onValueChange = { pNotes = it }, label = { Text("Catatan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { paymentTarget = null })
            },
            confirmButton = {
                val parsed = pAmount.toDoubleOrNull() ?: 0.0
                UkiyoButton(
                    text = if (isPayable) "Catat Bayar" else "Catat Terima",
                    containerColor = if (isPayable) Vermilion else Prussian,
                    enabled = parsed > 0 && (!pAffectWallet || pWallet.isNotBlank()),
                    onClick = {
                        vm.recordDebtPayment(
                            debt = target.debt,
                            amount = parsed,
                            date = pDate.ifBlank { todayIso() },
                            wallet = if (pAffectWallet) pWallet else "",
                            affectWallet = pAffectWallet && pWallet.isNotBlank(),
                            notes = pNotes
                        )
                        paymentTarget = null
                    }
                )
            }
        )
    }

    syncedHistoryTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { historyTarget = null },
            containerColor = WashiLight,
            title = {
                Text(
                    "Riwayat: ${target.debt.personName}",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Sumi
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Terbayar ${formatIdr(target.debt.paidAmount)} / ${formatIdr(target.debt.totalAmount)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Prussian
                    )
                    if (target.payments.isEmpty()) {
                        Text("Belum ada riwayat cicilan atau pelunasan.", fontSize = 12.sp, color = IndigoInk)
                    } else {
                        target.payments.forEach { p ->
                            val wName = walletMap[p.wallet]?.name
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
                                    Text(formatIdr(p.amount), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Sumi)
                                    Text(
                                        "${p.date}${if (p.affectWallet && !wName.isNullOrBlank()) " • $wName" else ""}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = IndigoInk
                                    )
                                    if (p.notes.isNotBlank()) {
                                        Text(p.notes, fontSize = 10.sp, color = IndigoInk)
                                    }
                                }
                                IconButton(
                                    onClick = { vm.deleteDebtPayment(p.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus Pembayaran", tint = Vermilion, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                UkiyoButton(text = "Tutup", containerColor = Prussian, onClick = { historyTarget = null })
            }
        )
    }

    deleteConfirmDebt?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmDebt = null },
            containerColor = WashiLight,
            title = { Text("Hapus Catatan?", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Text(
                    "Menghapus catatan ${target.personName} (${formatIdr(target.totalAmount)}) juga akan membatalkan transaksi dompet yang terkait.",
                    fontSize = 13.sp,
                    color = IndigoInk
                )
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { deleteConfirmDebt = null })
            },
            confirmButton = {
                UkiyoButton(
                    text = "Hapus",
                    containerColor = Vermilion,
                    onClick = {
                        vm.deleteDebt(target.id)
                        deleteConfirmDebt = null
                    }
                )
            }
        )
    }
}
