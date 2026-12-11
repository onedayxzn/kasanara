<script setup>
import { ref, onMounted } from 'vue'
import { RefreshCw, Download, Upload, ExternalLink, LogOut, TableProperties } from 'lucide-vue-next'
import { exportLocalBackup, importLocalBackup } from '../db/localDb'
import {
  connectGoogleAccount,
  disconnectGoogle,
  getGoogleSheetsConfig,
  isGoogleConnected,
  saveGoogleSheetsConfig,
} from '../services/googleSheetsService'
import { useBudgetingStore } from '../stores/budgeting'

const store = useBudgetingStore()

const clientId = ref('')
const spreadsheetId = ref('')
const autoSync = ref(true)
const connected = ref(false)
const feedback = ref('')
const busy = ref(false)
const fileInput = ref(null)

function loadConfig() {
  const cfg = getGoogleSheetsConfig()
  clientId.value = cfg.clientId
  spreadsheetId.value = cfg.spreadsheetId
  autoSync.value = cfg.autoSync
  connected.value = isGoogleConnected()
}

function saveSettings() {
  saveGoogleSheetsConfig({
    clientId: clientId.value,
    spreadsheetId: spreadsheetId.value,
    autoSync: autoSync.value,
  })
  feedback.value = 'Pengaturan Google Sheets tersimpan.'
}

async function handleConnectGoogle() {
  busy.value = true
  feedback.value = ''
  try {
    saveSettings()
    await connectGoogleAccount(clientId.value)
    connected.value = isGoogleConnected()
    const res = await store.triggerManualSheetsSync()
    loadConfig()
    feedback.value = `Terhubung ke Google! Spreadsheet otomatis siap (${res.pushed} push, ${res.pulled} pull).`
  } catch (err) {
    feedback.value = err.message || 'Gagal menghubungkan akun Google.'
  } finally {
    busy.value = false
  }
}

function handleDisconnect() {
  disconnectGoogle()
  connected.value = false
  feedback.value = 'Koneksi akun Google diputuskan. Data lokal tetap aman di perangkat.'
}

async function runSync() {
  busy.value = true
  feedback.value = ''
  try {
    const res = await store.triggerManualSheetsSync()
    loadConfig()
    feedback.value = `Sinkronisasi 2 arah selesai: ${res.pushed} push, ${res.pulled} pull.`
  } catch (err) {
    feedback.value = err.message || 'Sinkronisasi Google Sheets gagal.'
  } finally {
    busy.value = false
  }
}

async function downloadBackup() {
  const data = await exportLocalBackup()
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `budgeting-backup-${new Date().toISOString().slice(0, 10)}.json`
  a.click()
  URL.revokeObjectURL(url)
  feedback.value = 'File backup JSON berhasil diunduh.'
}

async function handleImportFile(event) {
  const file = event.target.files?.[0]
  if (!file) return
  try {
    const text = await file.text()
    await importLocalBackup(JSON.parse(text))
    await store.loadFromLocal()
    feedback.value = 'Data backup JSON berhasil dipulihkan ke perangkat.'
  } catch (err) {
    feedback.value = err.message || 'Gagal membaca file backup JSON.'
  } finally {
    event.target.value = ''
  }
}

onMounted(loadConfig)
</script>

<template>
  <div class="space-y-6 animate-ukiyo-enter">
    <div class="border-b-2 border-[#0D0D15] pb-4">
      <h2 class="text-2xl font-bold text-[#0D0D15]">Integrasi Google Sheets &amp; Backup</h2>
      <p class="text-sm text-[#2A4056]">
        Hubungkan akun Google Anda — aplikasi otomatis membuat 1 Spreadsheet di Google Drive dengan 4 tab dan menyinkronkan data 2 arah.
      </p>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <div class="lg:col-span-7 space-y-5">
        <div class="ukiyo-card p-6 space-y-4">
          <div class="flex items-center justify-between pb-3 border-b border-[#2A4056]/30">
            <span class="text-sm font-semibold text-[#0D0D15]">Status Koneksi Google</span>
            <span
              class="px-3 py-1 rounded-md text-xs font-mono font-semibold border border-[#0D0D15]"
              :class="connected ? 'bg-[#003153] text-[#F0E3CE]' : 'bg-[#E6D6BC] text-[#2A4056]'"
            >
              {{ connected ? 'Terhubung' : 'Mode Lokal Saja' }}
            </span>
          </div>

          <div class="space-y-4">
            <div>
              <label class="block text-sm font-medium text-[#0D0D15] mb-1">Google OAuth Client ID</label>
              <input
                v-model="clientId"
                class="ukiyo-input font-mono text-xs"
                placeholder="1234567890-xxxx.apps.googleusercontent.com"
              />
            </div>

            <div v-if="spreadsheetId" class="p-3 rounded-lg bg-[#F0E3CE] border border-[#0D0D15] flex items-center justify-between gap-2">
              <div class="min-w-0">
                <p class="text-xs font-semibold text-[#0D0D15]">Spreadsheet ID Aktif</p>
                <p class="text-xs font-mono text-[#2A4056] truncate">{{ spreadsheetId }}</p>
              </div>
              <a
                :href="`https://docs.google.com/spreadsheets/d/${spreadsheetId}`"
                target="_blank"
                rel="noopener"
                class="ukiyo-btn-secondary inline-flex items-center gap-1.5 text-xs shrink-0"
              >
                <ExternalLink class="w-3.5 h-3.5" />
                <span>Buka Sheet</span>
              </a>
            </div>

            <label class="flex items-center gap-2.5 text-sm text-[#0D0D15] cursor-pointer">
              <input v-model="autoSync" @change="saveSettings" type="checkbox" class="w-4 h-4 accent-[#E85D35]" />
              <span>Otomatis sinkronkan 2-arah ke Google Sheets saat online</span>
            </label>

            <div class="flex flex-wrap gap-2.5 pt-1">
              <button
                @click="handleConnectGoogle"
                :disabled="busy"
                class="ukiyo-btn-primary inline-flex items-center gap-2 text-sm"
              >
                <TableProperties class="w-4 h-4" />
                <span>{{ connected ? 'Hubungkan Ulang Google' : 'Hubungkan Akun Google' }}</span>
              </button>

              <button
                v-if="connected"
                @click="handleDisconnect"
                :disabled="busy"
                class="ukiyo-btn-secondary inline-flex items-center gap-2 text-sm"
              >
                <LogOut class="w-4 h-4" />
                <span>Putuskan</span>
              </button>
            </div>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          <button
            @click="runSync"
            :disabled="busy || !connected"
            class="sm:col-span-2 ukiyo-btn-primary flex items-center justify-center gap-2 text-sm"
          >
            <RefreshCw class="w-4 h-4" />
            <span>Sinkronkan 2 Arah Sekarang</span>
          </button>

          <button
            @click="downloadBackup"
            :disabled="busy"
            class="ukiyo-btn-secondary flex items-center justify-center gap-2 text-sm disabled:opacity-40"
          >
            <Download class="w-4 h-4 text-[#0D0D15]" />
            <span>Export Backup JSON</span>
          </button>

          <button
            @click="fileInput?.click()"
            :disabled="busy"
            class="ukiyo-btn-secondary flex items-center justify-center gap-2 text-sm disabled:opacity-40"
          >
            <Upload class="w-4 h-4 text-[#003153]" />
            <span>Import Restore JSON</span>
          </button>
          <input ref="fileInput" type="file" accept=".json,application/json" class="hidden" @change="handleImportFile" />
        </div>

        <p
          v-if="feedback || (store.syncState === 'error' && store.lastSyncMessage)"
          class="text-sm font-mono p-3.5 rounded-lg bg-[#003153] text-[#F0E3CE] border-2 border-[#0D0D15]"
        >
          {{ feedback || store.lastSyncMessage }}
        </p>
      </div>

      <aside class="lg:col-span-5 bg-[#003153] text-[#F0E3CE] border-2 border-[#0D0D15] rounded-lg p-6 shadow-[4px_4px_0px_#0D0D15] space-y-3">
        <p class="text-[11px] font-mono uppercase tracking-widest text-[#CC7722]">
          Struktur 1 Google Spreadsheet
        </p>
        <h3 class="text-base font-bold">4 Tab Otomatis (2-Way Sync)</h3>
        <div class="space-y-2 pt-1">
          <div
            v-for="[tabName, cols] in [
              ['Wallets', 'id, name, wallet_type, currency, initial_balance, current_balance'],
              ['Categories', 'id, name, category_type, color, updated_at'],
              ['Budgets', 'id, name, category, wallet, amount_limit, start_date, end_date'],
              ['Transactions', 'id, transaction_type, amount, date, description, wallet, target_wallet'],
            ]"
            :key="tabName"
            class="px-3 py-2 rounded-md bg-[#2A4056] border border-[#0D0D15]"
          >
            <p class="text-xs font-semibold">Tab: {{ tabName }}</p>
            <p class="text-[11px] font-mono text-[#F0E3CE]/80">{{ cols }}</p>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>
