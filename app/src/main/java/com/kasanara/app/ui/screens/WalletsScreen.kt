package com.kasanara.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasanara.app.data.db.WalletEntity
import com.kasanara.app.ui.KasanaraViewModel
import com.kasanara.app.ui.components.UkiyoButton
import com.kasanara.app.ui.components.UkiyoCard
import com.kasanara.app.ui.components.UkiyoDateField
import com.kasanara.app.ui.components.UkiyoDropdownField
import com.kasanara.app.ui.components.formatIdr
import com.kasanara.app.ui.components.todayIso
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight

@Composable
fun WalletsScreen(vm: KasanaraViewModel, initialTab: String = "wallets") {
    var activeSection by remember(initialTab) { mutableStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UkiyoButton(
                text = "Saldo Dompet",
                containerColor = if (activeSection == "wallets") Prussian else WashiLight,
                contentColor = if (activeSection == "wallets") Washi else Sumi,
                modifier = Modifier.weight(1f),
                onClick = { activeSection = "wallets" }
            )
            UkiyoButton(
                text = "Hutang",
                containerColor = if (activeSection == "debts") Prussian else WashiLight,
                contentColor = if (activeSection == "debts") Washi else Sumi,
                modifier = Modifier.weight(1f),
                onClick = { activeSection = "debts" }
            )
        }

        if (activeSection == "debts") {
            DebtsScreen(vm = vm)
        } else {
            WalletsContent(vm = vm)
        }
    }
}

@Composable
private fun WalletsContent(vm: KasanaraViewModel) {
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val totalBalance by vm.totalBalance.collectAsStateWithLifecycle()

    var showWalletDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var wName by remember { mutableStateOf("") }
    var wType by remember { mutableStateOf("bank") }
    var wInitBalance by remember { mutableStateOf("") }

    var showTransferDialog by remember { mutableStateOf(false) }
    var fromWallet by remember { mutableStateOf("") }
    var toWallet by remember { mutableStateOf("") }
    var transferAmt by remember { mutableStateOf("") }
    var transferDate by remember { mutableStateOf(todayIso()) }
    var transferDesc by remember { mutableStateOf("") }

    val walletTypes = listOf("bank" to "Rekening Bank", "cash" to "Tunai", "ewallet" to "E-Wallet", "investment" to "Investasi")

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
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dompet & Saldo", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Sumi)
                    Text("Total: ${formatIdr(totalBalance)}", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Prussian, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UkiyoButton(
                        text = "Transfer",
                        containerColor = Prussian,
                        enabled = wallets.size >= 2,
                        onClick = {
                            fromWallet = wallets.getOrNull(0)?.id ?: ""
                            toWallet = wallets.getOrNull(1)?.id ?: ""
                            transferAmt = ""
                            transferDate = todayIso()
                            transferDesc = ""
                            showTransferDialog = true
                        }
                    )
                    UkiyoButton(
                        text = "+ Dompet",
                        onClick = {
                            editingWallet = null
                            wName = ""
                            wType = "bank"
                            wInitBalance = ""
                            showWalletDialog = true
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(thickness = 2.dp, color = Sumi)
        }

        if (wallets.isEmpty()) {
            item {
                UkiyoCard {
                    Text("Belum ada dompet. Ketuk + Dompet untuk menambahkan sumber dana.", fontSize = 13.sp, color = IndigoInk)
                }
            }
        } else {
            items(wallets, key = { it.id }) { w ->
                UkiyoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Sumi)
                            Text(
                                walletTypes.firstOrNull { it.first == w.walletType }?.second ?: w.walletType,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = IndigoInk
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                editingWallet = w
                                wName = w.name
                                wType = w.walletType
                                wInitBalance = w.initialBalance.toLong().toString()
                                showWalletDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndigoInk, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { vm.deleteWallet(w.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Vermilion, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        formatIdr(w.currentBalance),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Prussian
                    )
                }
            }
        }
    }

    if (showWalletDialog) {
        AlertDialog(
            onDismissRequest = { showWalletDialog = false },
            containerColor = WashiLight,
            title = { Text(if (editingWallet == null) "Tambah Dompet" else "Edit Dompet", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = wName, onValueChange = { wName = it }, label = { Text("Nama Dompet") }, singleLine = true)
                    UkiyoDropdownField(
                        label = "Tipe",
                        selectedText = walletTypes.firstOrNull { it.first == wType }?.second ?: "Rekening Bank",
                        items = walletTypes,
                        itemLabel = { it.second },
                        onSelect = { wType = it.first }
                    )
                    OutlinedTextField(
                        value = wInitBalance,
                        onValueChange = { wInitBalance = it },
                        label = { Text("Saldo Awal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                UkiyoButton(text = "Simpan", onClick = {
                    val bal = wInitBalance.toDoubleOrNull() ?: 0.0
                    if (wName.isNotBlank()) {
                        vm.saveWallet(wName, wType, bal, editingWallet?.id)
                        showWalletDialog = false
                    }
                })
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { showWalletDialog = false })
            }
        )
    }

    if (showTransferDialog) {
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            containerColor = WashiLight,
            title = { Text("Transfer Antar-Dompet", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = Sumi) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    UkiyoDropdownField(
                        label = "Dari Dompet",
                        selectedText = wallets.firstOrNull { it.id == fromWallet }?.name ?: "-",
                        items = wallets,
                        itemLabel = { it.name },
                        onSelect = { fromWallet = it.id }
                    )
                    UkiyoDropdownField(
                        label = "Ke Dompet",
                        selectedText = wallets.firstOrNull { it.id == toWallet }?.name ?: "-",
                        items = wallets.filter { it.id != fromWallet },
                        itemLabel = { it.name },
                        onSelect = { toWallet = it.id }
                    )
                    OutlinedTextField(
                        value = transferAmt,
                        onValueChange = { transferAmt = it },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    UkiyoDateField(label = "Tanggal", value = transferDate, onDateSelected = { transferDate = it })
                    OutlinedTextField(
                        value = transferDesc,
                        onValueChange = { transferDesc = it },
                        label = { Text("Catatan") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                UkiyoButton(text = "Transfer", containerColor = Prussian, onClick = {
                    val amt = transferAmt.toDoubleOrNull() ?: 0.0
                    if (fromWallet.isNotBlank() && toWallet.isNotBlank() && fromWallet != toWallet && amt > 0) {
                        vm.saveTransactionWithSplit(
                            transactionType = "transfer",
                            amount = amt,
                            date = transferDate,
                            description = transferDesc.ifBlank { "Transfer antar-dompet" },
                            wallet = fromWallet,
                            targetWallet = toWallet,
                            category = null,
                            budgetId = null,
                            targetBudget = null,
                            donorBudgetId = null
                        )
                        showTransferDialog = false
                    }
                })
            },
            dismissButton = {
                UkiyoButton(text = "Batal", containerColor = Washi, contentColor = Sumi, onClick = { showTransferDialog = false })
            }
        )
    }
}
