package com.kasanara.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasanara.app.ui.KasanaraViewModel
import com.kasanara.app.ui.components.UkiyoButton
import com.kasanara.app.ui.components.UkiyoCard
import com.kasanara.app.ui.components.todayIso
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupSyncScreen(vm: KasanaraViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetsCfg by vm.sheetsConfig.collectAsStateWithLifecycle()
    val sheetsSyncing by vm.sheetsSyncing.collectAsStateWithLifecycle()
    val sheetsMessage by vm.sheetsMessage.collectAsStateWithLifecycle()

    var statusMessage by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = vm.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
            }.onSuccess {
                isError = false
                statusMessage = "Backup JSON berhasil disimpan."
            }.onFailure {
                isError = true
                statusMessage = "Gagal export: ${it.message}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("File tidak terbaca.")
                }
                vm.importBackupJson(raw)
            }.onSuccess { count ->
                isError = false
                statusMessage = "Berhasil memulihkan $count data dari backup JSON."
            }.onFailure {
                isError = true
                statusMessage = "Gagal import: ${it.message}"
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Washi),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Google Sheets & Backup", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Sumi)
                Text("Sinkronkan 2 arah ke Google Sheets atau simpan cadangan JSON", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = IndigoInk)
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(thickness = 2.dp, color = Sumi)
            }
        }

        item {
            UkiyoCard {
                Text("Sinkronisasi Google Sheets", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Sumi)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Hubungkan akun Google Anda untuk mencadangkan dan menyinkronkan data ke Spreadsheet 'Kasanara - Data' di Google Drive pribadi Anda.",
                    fontSize = 12.sp,
                    color = IndigoInk
                )
                Spacer(Modifier.height(12.dp))

                if (!sheetsCfg.isConnected) {
                    UkiyoButton(
                        text = "Hubungkan Akun Google",
                        containerColor = Prussian,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.connectGoogle(context) }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Otomatis sinkronkan saat online", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Sumi)
                        Switch(
                            checked = sheetsCfg.autoSync,
                            onCheckedChange = { vm.setAutoSync(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Washi, checkedTrackColor = Prussian)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        UkiyoButton(
                            text = if (sheetsSyncing) "Menyinkronkan..." else "Sinkronkan Sekarang",
                            containerColor = Prussian,
                            enabled = !sheetsSyncing,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.syncGoogleSheets() }
                        )
                        UkiyoButton(
                            text = "Putuskan",
                            containerColor = Vermilion,
                            onClick = { vm.disconnectGoogle() }
                        )
                    }
                }

                if (sheetsMessage.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        sheetsMessage,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Prussian
                    )
                }
            }
        }

        item {
            UkiyoCard {
                Text("Cadangan Data JSON", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Sumi)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ekspor seluruh data (Dompet, Kategori, Anggaran, Transaksi, dan Tagihan) ke file .json sebagai cadangan atau untuk dipindahkan ke perangkat lain.",
                    fontSize = 12.sp,
                    color = IndigoInk
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    UkiyoButton(
                        text = "Export JSON",
                        containerColor = Prussian,
                        modifier = Modifier.weight(1f),
                        onClick = { exportLauncher.launch("kasanara-backup-${todayIso()}.json") }
                    )
                    UkiyoButton(
                        text = "Import JSON",
                        containerColor = Vermilion,
                        modifier = Modifier.weight(1f),
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                    )
                }
                if (statusMessage.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        statusMessage,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isError) Vermilion else Prussian
                    )
                }
            }
        }
    }
}
