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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasanara.app.ui.KasanaraViewModel
import com.kasanara.app.data.repository.DomainCalculations
import com.kasanara.app.ui.components.BarChartCanvas
import com.kasanara.app.ui.components.ChartSlice
import com.kasanara.app.ui.components.DoughnutChartCanvas
import com.kasanara.app.ui.components.MonthlyTrendChartCanvas
import com.kasanara.app.ui.components.UkiyoButton
import com.kasanara.app.ui.components.UkiyoCard
import com.kasanara.app.ui.components.UkiyoDateField
import com.kasanara.app.ui.components.UkiyoDropdownField
import com.kasanara.app.ui.components.UkiyoProgressBar
import com.kasanara.app.ui.components.formatIdr
import com.kasanara.app.ui.components.parseHexColor
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Ochre
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight
import kotlin.math.abs

@Composable
fun DashboardScreen(
    vm: KasanaraViewModel,
    onNavigateBills: () -> Unit,
    onNavigateWallets: () -> Unit,
    onNavigateBudgets: () -> Unit,
    onNavigateDebts: () -> Unit = {}
) {
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val groupedBudgets by vm.groupedBudgets.collectAsStateWithLifecycle()
    val upcomingBills by vm.upcomingBills.collectAsStateWithLifecycle()
    val debtSummary by vm.debtSummary.collectAsStateWithLifecycle()
    val totalBalance by vm.totalBalance.collectAsStateWithLifecycle()

    var showFilters by remember { mutableStateOf(false) }
    var selectedWallet by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }

    val activeFilterCount = listOf(selectedWallet, startDate, endDate).count { it.isNotBlank() }

    val filteredTx = remember(transactions, selectedWallet, startDate, endDate) {
        transactions.filter { tx ->
            if (selectedWallet.isNotBlank() && tx.wallet != selectedWallet && tx.targetWallet != selectedWallet) {
                return@filter false
            }
            if (startDate.isNotBlank() && tx.date < startDate) return@filter false
            if (endDate.isNotBlank() && tx.date > endDate) return@filter false
            true
        }
    }

    val totalIncome = remember(filteredTx) {
        filteredTx.filter { it.transactionType == "income" }.sumOf { it.amount }
    }
    val totalExpense = remember(filteredTx) {
        filteredTx.filter { it.transactionType == "expense" }.sumOf { it.amount }
    }

    val slices = remember(filteredTx, categories) {
        val catMap = categories.associateBy { it.id }
        val sums = LinkedHashMap<String, Pair<Double, Color>>()
        for (tx in filteredTx) {
            if (tx.transactionType != "expense") continue
            val cat = tx.category?.let { catMap[it] }
            val label = cat?.name ?: "Lainnya"
            val color = parseHexColor(cat?.color ?: "#E85D35")
            val prev = sums[label]
            sums[label] = (prev?.first ?: 0.0) + tx.amount to (prev?.second ?: color)
        }
        sums.entries.map { ChartSlice(it.key, it.value.first, it.value.second) }
    }

    val dueSoonBills = remember(upcomingBills) { upcomingBills.filter { it.daysLeft <= 7 }.take(3) }
    val monthlyTrend = remember(transactions) { DomainCalculations.computeMonthlyTrend(transactions, monthsCount = 6) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Ringkasan Keuangan",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Sumi
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(if (showFilters || activeFilterCount > 0) Prussian else WashiLight, RoundedCornerShape(8.dp))
                            .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                            .clickable { showFilters = !showFilters }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = "Filter",
                                tint = if (showFilters || activeFilterCount > 0) Washi else Sumi,
                                modifier = Modifier.size(14.dp)
                            )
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
                            val walletOptions = listOf("" to "Semua Dompet") + wallets.map { it.id to it.name }
                            UkiyoDropdownField(
                                label = "Dompet",
                                selectedText = walletOptions.firstOrNull { it.first == selectedWallet }?.second ?: "Semua Dompet",
                                items = walletOptions,
                                itemLabel = { it.second },
                                onSelect = { selectedWallet = it.first }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UkiyoDateField(
                                    label = "Dari Tanggal",
                                    value = startDate,
                                    onDateSelected = { startDate = it },
                                    modifier = Modifier.weight(1f)
                                )
                                UkiyoDateField(
                                    label = "Sampai Tanggal",
                                    value = endDate,
                                    onDateSelected = { endDate = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (activeFilterCount > 0) {
                                Text(
                                    "Reset Filter",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Vermilion,
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .clickable {
                                            selectedWallet = ""
                                            startDate = ""
                                            endDate = ""
                                        }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 2.dp, color = Sumi)
            }
        }

        if (dueSoonBills.isNotEmpty()) {
            item {
                UkiyoCard(backgroundColor = Color(0xFFF3DFBE), contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Vermilion, RoundedCornerShape(6.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = Washi, modifier = Modifier.size(16.dp))
                            }
                            Column {
                                Text(
                                    "${dueSoonBills.size} Tagihan Jatuh Tempo",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Sumi
                                )
                                Text(
                                    dueSoonBills.joinToString(" • ") { it.bill.title },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = IndigoInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        UkiyoButton(text = "Bayar", onClick = onNavigateBills, containerColor = Prussian)
                    }
                }
            }
        }

        item {
            UkiyoCard(backgroundColor = Prussian) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "TOTAL SALDO AKTIF",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Washi.copy(alpha = 0.8f)
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Vermilion, RoundedCornerShape(6.dp))
                            .border(1.dp, Sumi, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Wallet, contentDescription = null, tint = Washi, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    formatIdr(totalBalance),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = Washi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Dari ${wallets.size} dompet aktif",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Washi.copy(alpha = 0.8f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Dompet", Icons.Default.Wallet, onNavigateWallets),
                    Triple("Anggaran", Icons.Default.PieChart, onNavigateBudgets),
                    Triple("Tagihan", Icons.Default.ReceiptLong, onNavigateBills),
                    Triple("Hutang", Icons.Default.RequestQuote, onNavigateDebts)
                ).forEach { (label, icon, onClick) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .background(WashiLight, RoundedCornerShape(8.dp))
                            .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                            .clickable(onClick = onClick)
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        Icon(icon, contentDescription = label, tint = Prussian, modifier = Modifier.size(18.dp))
                        Text(
                            label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Sumi,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (debtSummary.activePayableCount > 0 || debtSummary.activeReceivableCount > 0) {
            item {
                UkiyoCard(modifier = Modifier.clickable { onNavigateDebts() }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Hutang & Piutang",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Sumi
                        )
                        Text(
                            "Kelola",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Vermilion
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HUTANG SAYA", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = IndigoInk)
                            Text(
                                formatIdr(debtSummary.totalPayableRemaining),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Vermilion
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PIUTANG", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = IndigoInk)
                            Text(
                                formatIdr(debtSummary.totalReceivableRemaining),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Prussian
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                UkiyoCard(modifier = Modifier.weight(1f)) {
                    Text("PEMASUKAN", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatIdr(totalIncome),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Prussian,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UkiyoCard(modifier = Modifier.weight(1f)) {
                    Text("PENGELUARAN", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatIdr(totalExpense),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Vermilion,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            UkiyoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saldo per Dompet", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Sumi)
                    Text(
                        "Kelola Dompet",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Vermilion,
                        modifier = Modifier.clickable { onNavigateWallets() }
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (wallets.isEmpty()) {
                    Text("Belum ada dompet.", fontSize = 12.sp, color = IndigoInk)
                } else {
                    wallets.forEach { w ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(w.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Sumi)
                            Text(formatIdr(w.currentBalance), fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Prussian)
                        }
                    }
                }
            }
        }

        item {
            UkiyoCard {
                Text("Pengeluaran per Kategori", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Sumi)
                Spacer(Modifier.height(10.dp))
                DoughnutChartCanvas(slices)
            }
        }

        item {
            UkiyoCard {
                Text("Arus Kas", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Sumi)
                Spacer(Modifier.height(10.dp))
                BarChartCanvas(totalIncome, totalExpense)
            }
        }

        item {
            UkiyoCard {
                Text("Tren 6 Bulan Terakhir", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Sumi)
                Spacer(Modifier.height(8.dp))
                MonthlyTrendChartCanvas(monthlyTrend)
            }
        }

        item {
            UkiyoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Progres Anggaran", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Sumi)
                    Text(
                        "Atur Anggaran",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Vermilion,
                        modifier = Modifier.clickable { onNavigateBudgets() }
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (groupedBudgets.isEmpty()) {
                    Text("Belum ada anggaran dibuat.", fontSize = 12.sp, color = IndigoInk)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        groupedBudgets.forEach { g ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${g.categoryName} (${if (g.hasGlobal) "Semua" else "${g.items.size} Dompet"})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = Sumi
                                    )
                                    Text(
                                        "${if (g.totalRemaining < 0) "Melebihi" else "Sisa"} ${formatIdr(abs(g.totalRemaining))}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (g.totalRemaining < 0) Vermilion else Prussian
                                    )
                                }
                                UkiyoProgressBar(g.totalPercentage)
                                if (g.unallocatedSpent > 0) {
                                    Text(
                                        "⚠ ${formatIdr(g.unallocatedSpent)} di luar dompet anggaran (${g.unallocatedWallets.joinToString(", ")})",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = Vermilion
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
