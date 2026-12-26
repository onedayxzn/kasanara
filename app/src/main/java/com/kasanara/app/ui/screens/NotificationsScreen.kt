package com.kasanara.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.kasanara.app.ui.components.formatIdr
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Ochre
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight
import kotlin.math.abs

@Composable
fun NotificationsDropdown(
    expanded: Boolean,
    vm: KasanaraViewModel,
    onDismiss: () -> Unit,
    onOpenBillsTab: () -> Unit,
    onOpenBudgetsTab: () -> Unit,
    onOpenDebtsTab: () -> Unit = {}
) {
    val upcomingBills by vm.upcomingBills.collectAsStateWithLifecycle()
    val groupedBudgets by vm.groupedBudgets.collectAsStateWithLifecycle()
    val debtViews by vm.debtViews.collectAsStateWithLifecycle()

    val billAlerts = remember(upcomingBills) { upcomingBills.filter { it.daysLeft <= 7 } }
    val budgetAlerts = remember(groupedBudgets) {
        groupedBudgets.filter { it.totalPercentage >= 80 || it.totalRemaining < 0 || it.unallocatedSpent > 0 }
    }
    val debtAlerts = remember(debtViews) {
        debtViews.filter { it.debt.status != "paid" && it.daysLeft != null && it.daysLeft <= 7 }
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .width(290.dp)
            .background(WashiLight)
            .border(1.5.dp, Sumi, RoundedCornerShape(4.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Pemberitahuan",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Sumi
            )
            HorizontalDivider(thickness = 1.dp, color = Sumi)

            if (billAlerts.isEmpty() && budgetAlerts.isEmpty() && debtAlerts.isEmpty()) {
                Text(
                    "Belum ada pemberitahuan. Semua tagihan, anggaran, dan hutang aman.",
                    fontSize = 12.sp,
                    color = IndigoInk,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                billAlerts.forEach { item ->
                    val urgent = item.daysLeft <= 0
                    val whenTxt = when {
                        item.daysLeft < 0 -> "Telat ${abs(item.daysLeft)} hari"
                        item.daysLeft == 0L -> "Jatuh tempo hari ini"
                        else -> "${item.daysLeft} hari lagi"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (urgent) Color(0xFFFDE8E2) else Color(0xFFF3DFBE), RoundedCornerShape(6.dp))
                            .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                            .clickable {
                                onDismiss()
                                onOpenBillsTab()
                            }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(if (urgent) Vermilion else Ochre, RoundedCornerShape(5.dp))
                                .border(1.dp, Sumi, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = Washi, modifier = Modifier.size(13.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.bill.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Sumi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$whenTxt • ${formatIdr(item.bill.amount)}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                        }
                        Text("Buka", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Prussian)
                    }
                }

                budgetAlerts.forEach { g ->
                    val msg = when {
                        g.totalRemaining < 0 -> "Melebihi ${formatIdr(abs(g.totalRemaining))}"
                        g.unallocatedSpent > 0 -> "${formatIdr(g.unallocatedSpent)} di luar dompet"
                        else -> "Terpakai ${g.totalPercentage}%"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Washi, RoundedCornerShape(6.dp))
                            .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                            .clickable {
                                onDismiss()
                                onOpenBudgetsTab()
                            }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Vermilion, modifier = Modifier.size(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.categoryName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Sumi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(msg, fontSize = 10.sp, color = IndigoInk)
                        }
                        Text("Cek", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Prussian)
                    }
                }

                debtAlerts.forEach { item ->
                    val d = item.debt
                    val days = item.daysLeft ?: 0L
                    val urgent = days <= 0L
                    val whenTxt = when {
                        days < 0L -> "Telat ${abs(days)} hari"
                        days == 0L -> "Jatuh tempo hari ini"
                        else -> "$days hari lagi"
                    }
                    val label = if (d.debtType == "payable") "Hutang: ${d.personName}" else "Piutang: ${d.personName}"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (urgent) Color(0xFFFDE8E2) else Color(0xFFF3DFBE), RoundedCornerShape(6.dp))
                            .border(1.dp, Sumi, RoundedCornerShape(6.dp))
                            .clickable {
                                onDismiss()
                                onOpenDebtsTab()
                            }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(if (d.debtType == "payable") Vermilion else Prussian, RoundedCornerShape(5.dp))
                                .border(1.dp, Sumi, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = Washi, modifier = Modifier.size(13.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Sumi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$whenTxt • Sisa ${formatIdr(item.remainingAmount)}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                        }
                        Text("Buka", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Prussian)
                    }
                }
            }
        }
    }
}
