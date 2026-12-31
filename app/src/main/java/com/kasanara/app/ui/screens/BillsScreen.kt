package com.kasanara.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.kasanara.app.data.db.BillEntity
import com.kasanara.app.data.repository.DomainCalculations
import com.kasanara.app.ui.KasanaraViewModel
import com.kasanara.app.ui.components.UkiyoButton
import com.kasanara.app.ui.components.UkiyoCard
import com.kasanara.app.ui.components.UkiyoConfirmDialog
import com.kasanara.app.ui.components.UkiyoDateField
import com.kasanara.app.ui.components.UkiyoDropdownField
import com.kasanara.app.ui.components.UkiyoSegmentedTabs
import com.kasanara.app.ui.components.UkiyoTimeField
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
fun BillsScreen(vm: KasanaraViewModel, onRequestNotificationPermission: () -> Unit) {
    val bills by vm.bills.collectAsStateWithLifecycle()
    val upcomingBills by vm.upcomingBills.collectAsStateWithLifecycle()
    val dueCount by vm.dueBillsCount.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("unpaid") }
    val paidBills = remember(bills) { bills.filter { it.isPaid } }
    val totalUnpaid = remember(upcomingBills) { upcomingBills.sumOf { it.bill.amount } }

    var showDialog by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillEntity?>(null) }
    var bTitle by remember { mutableStateOf("") }
    var bAmount by remember { mutableStateOf("") }
    var bDue by remember { mutableStateOf(todayIso()) }
    var bStartDate by remember { mutableStateOf(todayIso()) }
    var bFreq by remember { mutableStateOf("monthly") }
    var bInterval by remember { mutableStateOf("1") }
    var bRemind by remember { mutableIntStateOf(1) }
    var bRemindTime by remember { mutableStateOf("09:00") }
    var bWallet by remember { mutableStateOf("") }
    var bCategory by remember { mutableStateOf("") }
    var bNotes by remember { mutableStateOf("") }

    var payBillTarget by remember { mutableStateOf<BillEntity?>(null) }
    var payWallet by remember { mutableStateOf("") }
    var payDate by remember { mutableStateOf(todayIso()) }
    var deleteConfirmBill by remember { mutableStateOf<BillEntity?>(null) }

    val freqOpts = listOf(
        "monthly" to "Bulanan",
        "weekly" to "Mingguan",
        "every_n_weeks" to "Per N Minggu",
        "every_n_days" to "Per N Hari",
        "yearly" to "Tahunan",
        "once" to "Sekali Bayar"
    )
    val remindOpts = listOf(0 to "Hari H", 1 to "H-1", 3 to "H-3", 7 to "H-7")

    fun frequencyDisplay(b: BillEntity): String = when (b.frequency) {
        "every_n_weeks" -> "Tiap ${b.intervalCount} minggu"
        "every_n_days" -> "Tiap ${b.intervalCount} hari"
        else -> freqOpts.firstOrNull { it.first == b.frequency }?.second ?: b.frequency
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pengingat Tagihan", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Sumi)
                UkiyoButton(
                    text = "+ Tagihan",
                    onClick = {
                        onRequestNotificationPermission()
                        editingBill = null
                        bTitle = ""
                        bAmount = ""
                        bDue = todayIso()
                        bStartDate = todayIso()
                        bFreq = "monthly"
                        bInterval = "1"
                        bRemind = 1
                        bRemindTime = "09:00"
                        bWallet = wallets.firstOrNull()?.id ?: ""
                        bCategory = categories.firstOrNull { it.categoryType == "expense" }?.id ?: ""
                        bNotes = ""
                        showDialog = true
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(thickness = 2.dp, color = Sumi)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                UkiyoCard(modifier = Modifier.weight(1f)) {
                    Text("TOTAL BELUM DIBAYAR", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                    Spacer(Modifier.height(4.dp))
                    Text(formatIdr(totalUnpaid), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Sumi)
                }
                UkiyoCard(modifier = Modifier.weight(1f)) {
                    Text("SEGERA JATUH TEMPO", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                    Spacer(Modifier.height(4.dp))
                    Text("$dueCount Tagihan", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Vermilion)
                }
            }
        }

        item {
            UkiyoSegmentedTabs(
                options = listOf(
                    "unpaid" to "Belum Bayar (${upcomingBills.size})",
                    "paid" to "Lunas (${paidBills.size})"
                ),
                selected = activeTab,
                onSelect = { activeTab = it }
            )
        }

        if (activeTab == "unpaid") {
            if (upcomingBills.isEmpty()) {
                item {
                    UkiyoCard {
                        Text("Belum ada tagihan aktif. Ketuk + Tagihan untuk membuat pengingat.", fontSize = 13.sp, color = IndigoInk)
                    }
                }
            } else {
                items(upcomingBills, key = { it.bill.id }) { item ->
                    val b = item.bill
                    val (badgeTxt, badgeBg, badgeFg) = when (item.urgency) {
                        "overdue" -> Triple("Telat ${abs(item.daysLeft)} hari", Vermilion, Washi)
                        "due_today" -> Triple("Jatuh Tempo Hari Ini", Ochre, Sumi)
                        "due_soon" -> Triple("${item.daysLeft} hari lagi", Color(0xFFF3DFBE), Sumi)
                        else -> Triple("${item.daysLeft} hari lagi", Washi, IndigoInk)
                    }
                    UkiyoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(b.title, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Sumi, modifier = Modifier.weight(1f))
                            Text(
                                badgeTxt,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                modifier = Modifier
                                    .background(badgeBg, RoundedCornerShape(4.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${b.dueDate} • ${frequencyDisplay(b)} • ${item.walletName}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = IndigoInk
                        )
                        val remindLabel = remindOpts.firstOrNull { it.first == b.remindDaysBefore }?.second ?: "H-${b.remindDaysBefore}"
                        Text(
                            "Pengingat: $remindLabel pukul ${b.remindTime}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Prussian
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(formatIdr(b.amount), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Vermilion)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UkiyoButton(
                                    text = "Bayar",
                                    containerColor = Prussian,
                                    onClick = {
                                        payBillTarget = b
                                        payWallet = b.wallet.ifBlank { wallets.firstOrNull()?.id ?: "" }
                                        payDate = todayIso()
                                    }
                                )
                                IconButton(onClick = {
                                    editingBill = b
                                    bTitle = b.title
                                    bAmount = b.amount.toLong().toString()
                                    bDue = b.dueDate
                                    bStartDate = b.dueDate
                                    bFreq = b.frequency
                                    bInterval = b.intervalCount.toString()
                                    bRemind = b.remindDaysBefore
                                    bRemindTime = b.remindTime
                                    bWallet = b.wallet
                                    bCategory = b.category
                                    bNotes = b.notes
                                    showDialog = true
                                }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndigoInk, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deleteConfirmBill = b }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Vermilion, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (paidBills.isEmpty()) {
                item {
                    UkiyoCard { Text("Belum ada tagihan sekali bayar yang lunas.", fontSize = 13.sp, color = IndigoInk) }
                }
            } else {
                items(paidBills, key = { it.id }) { b ->
                    UkiyoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(b.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Sumi)
                                    Text(
                                        "Lunas",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Washi,
                                        modifier = Modifier
                                            .background(Prussian, RoundedCornerShape(4.dp))
                                            .border(1.dp, Sumi, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                val paidDateLabel = b.lastPaidAt?.take(10)?.takeIf { it.isNotBlank() }
                                Text(
                                    if (paidDateLabel != null) "Dibayar: $paidDateLabel" else "Jatuh tempo: ${b.dueDate}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = IndigoInk
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(formatIdr(b.amount), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Sumi)
                                IconButton(onClick = { deleteConfirmBill = b }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Vermilion, modifier = Modifier.size(18.dp))
                                }
                            }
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
            title = { Text(if (editingBill == null) "Tambah Tagihan" else "Edit Tagihan", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bTitle, onValueChange = { bTitle = it }, label = { Text("Nama Tagihan") }, singleLine = true)
                    OutlinedTextField(
                        value = bAmount,
                        onValueChange = { bAmount = it },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    UkiyoDropdownField("Frekuensi", freqOpts.firstOrNull { it.first == bFreq }?.second ?: "Bulanan", freqOpts, { it.second }, { bFreq = it.first })
                    if (bFreq == "every_n_weeks" || bFreq == "every_n_days") {
                        val unitLabel = if (bFreq == "every_n_weeks") "minggu" else "hari"
                        OutlinedTextField(
                            value = bInterval,
                            onValueChange = { bInterval = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Setiap berapa $unitLabel") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                    if (bFreq == "once") {
                        UkiyoDateField("Tanggal Jatuh Tempo", bDue, onDateSelected = { bDue = it })
                    } else {
                        UkiyoDateField(
                            label = if (editingBill == null) "Tanggal Tagihan Awal" else "Tanggal Jatuh Tempo",
                            value = if (editingBill == null) bStartDate else bDue,
                            onDateSelected = {
                                if (editingBill == null) bStartDate = it else bDue = it
                            }
                        )
                        val step = (bInterval.toIntOrNull() ?: 1).coerceAtLeast(1)
                        val autoDue = if (editingBill == null) {
                            DomainCalculations.advanceDueDate(bStartDate, bFreq, step)
                        } else {
                            bDue
                        }
                        Text(
                            "Jatuh tempo otomatis: $autoDue",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Prussian
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UkiyoDropdownField(
                            label = "Hari Pengingat",
                            selectedText = remindOpts.firstOrNull { it.first == bRemind }?.second ?: "H-1",
                            items = remindOpts,
                            itemLabel = { it.second },
                            onSelect = { bRemind = it.first },
                            modifier = Modifier.weight(1f)
                        )
                        UkiyoTimeField(
                            label = "Jam Pengingat",
                            value = bRemindTime,
                            onTimeSelected = { bRemindTime = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val walOpts = listOf("" to "Pilih saat membayar") + wallets.map { it.id to it.name }
                    UkiyoDropdownField("Dompet Default", walOpts.firstOrNull { it.first == bWallet }?.second ?: "Pilih saat membayar", walOpts, { it.second }, { bWallet = it.first })
                    val catOpts = listOf("" to "Tanpa kategori") + categories.filter { it.categoryType == "expense" }.map { it.id to it.name }
                    UkiyoDropdownField("Kategori", catOpts.firstOrNull { it.first == bCategory }?.second ?: "Tanpa kategori", catOpts, { it.second }, { bCategory = it.first })
                    OutlinedTextField(value = bNotes, onValueChange = { bNotes = it }, label = { Text("Catatan") }, singleLine = true)
                }
            },
            confirmButton = {
                UkiyoButton(text = "Simpan", onClick = {
                    val amt = bAmount.toDoubleOrNull() ?: 0.0
                    if (bTitle.isNotBlank() && amt > 0) {
                        val step = (bInterval.toIntOrNull() ?: 1).coerceAtLeast(1)
                        val computedDue = if (editingBill == null && bFreq != "once") {
                            DomainCalculations.advanceDueDate(bStartDate, bFreq, step)
                        } else {
                            bDue
                        }
                        val entity = BillEntity(
                            id = editingBill?.id ?: "",
                            title = bTitle,
                            amount = amt,
                            dueDate = computedDue,
                            frequency = bFreq,
                            intervalCount = step,
                            remindDaysBefore = bRemind,
                            remindTime = bRemindTime,
                            wallet = bWallet,
                            category = bCategory,
                            notes = bNotes,
                            isPaid = editingBill?.isPaid ?: false,
                            lastPaidAt = editingBill?.lastPaidAt
                        )
                        showDialog = false
                        vm.saveBill(entity)
                    }
                })
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { showDialog = false })
            }
        )
    }

    payBillTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { payBillTarget = null },
            containerColor = WashiLight,
            title = { Text("Bayar Tagihan", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.title} — ${formatIdr(target.amount)}", fontWeight = FontWeight.Bold, color = Vermilion)
                    UkiyoDropdownField(
                        label = "Bayar dari Dompet",
                        selectedText = wallets.firstOrNull { it.id == payWallet }?.name ?: "Pilih Dompet",
                        items = wallets,
                        itemLabel = { "${it.name} (${formatIdr(it.currentBalance)})" },
                        onSelect = { payWallet = it.id }
                    )
                    UkiyoDateField("Tanggal Bayar", payDate, onDateSelected = { payDate = it })
                }
            },
            confirmButton = {
                UkiyoButton(text = "Konfirmasi Bayar", containerColor = Prussian, onClick = {
                    if (payWallet.isNotBlank()) {
                        vm.payBill(target, payWallet, payDate)
                        payBillTarget = null
                    }
                })
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { payBillTarget = null })
            }
        )
    }

    deleteConfirmBill?.let { target ->
        UkiyoConfirmDialog(
            title = "Hapus Tagihan?",
            message = "Tagihan \"${target.title}\" (${formatIdr(target.amount)}) beserta pengingatnya akan dihapus.",
            onDismiss = { deleteConfirmBill = null },
            onConfirm = {
                vm.deleteBill(target.id)
                deleteConfirmBill = null
            }
        )
    }
}
