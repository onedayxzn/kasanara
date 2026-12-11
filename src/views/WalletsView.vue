<script setup>
import { ref } from 'vue'
import { Plus, ArrowRightLeft, Trash2, Edit2, Wallet } from 'lucide-vue-next'
import { useBudgetingStore } from '../stores/budgeting'
import { formatCurrency, todayISO } from '../utils/format'

const store = useBudgetingStore()

const showWalletModal = ref(false)
const editingId = ref(null)
const walletForm = ref({
  name: '',
  wallet_type: 'bank',
  currency: 'IDR',
  initial_balance: 0,
})

const showTransferModal = ref(false)
const transferForm = ref({
  wallet: '',
  target_wallet: '',
  amount: '',
  date: todayISO(),
  description: 'Transfer antar-dompet',
})

function openNewWallet() {
  editingId.value = null
  walletForm.value = { name: '', wallet_type: 'bank', currency: 'IDR', initial_balance: 0 }
  showWalletModal.value = true
}

function openEditWallet(w) {
  editingId.value = w.id
  walletForm.value = {
    name: w.name,
    wallet_type: w.wallet_type,
    currency: w.currency || 'IDR',
    initial_balance: Number(w.initial_balance || 0),
  }
  showWalletModal.value = true
}

async function submitWallet() {
  await store.saveWallet(walletForm.value, editingId.value)
  showWalletModal.value = false
}

async function submitTransfer() {
  if (!transferForm.value.wallet || !transferForm.value.target_wallet) return
  if (transferForm.value.wallet === transferForm.value.target_wallet) return
  await store.saveTransaction({
    transaction_type: 'transfer',
    amount: transferForm.value.amount,
    date: transferForm.value.date,
    description: transferForm.value.description,
    wallet: transferForm.value.wallet,
    target_wallet: transferForm.value.target_wallet,
  })
  showTransferModal.value = false
}
</script>

<template>
  <div class="space-y-6 animate-ukiyo-enter">
    <div class="flex flex-wrap items-end justify-between gap-3 border-b-2 border-[#0D0D15] pb-4">
      <div>
        <h2 class="text-2xl font-bold text-[#0D0D15]">Multi-Wallet</h2>
        <p class="text-sm text-[#2A4056]">Kelola sumber dana dan mutasi transfer antar-dompet</p>
      </div>
      <div class="flex gap-2.5">
        <button
          @click="showTransferModal = true"
          :disabled="store.wallets.length < 2"
          class="ukiyo-btn-secondary inline-flex items-center gap-1.5 text-sm disabled:opacity-40"
        >
          <ArrowRightLeft class="w-4 h-4" />
          <span>Transfer</span>
        </button>
        <button
          @click="openNewWallet"
          class="ukiyo-btn-primary inline-flex items-center gap-1.5 text-sm"
        >
          <Plus class="w-4 h-4" />
          <span>Tambah Dompet</span>
        </button>
      </div>
    </div>

    <!-- Empty State -->
    <div v-if="store.wallets.length === 0" class="ukiyo-card p-10 text-center space-y-3">
      <Wallet class="w-10 h-10 text-[#2A4056] mx-auto" />
      <h3 class="text-base font-bold text-[#0D0D15]">Belum Ada Dompet</h3>
      <p class="text-sm text-[#2A4056] max-w-md mx-auto">
        Tambahkan rekening bank, dompet tunai, atau e-wallet untuk mulai mencatat saldo dan transaksi.
      </p>
      <button @click="openNewWallet" class="ukiyo-btn-primary text-sm inline-flex items-center gap-1.5">
        <Plus class="w-4 h-4" />
        <span>Tambah Dompet Pertama</span>
      </button>
    </div>

    <!-- 2-Column Woodblock Panel Grid (No 3-equal-columns) -->
    <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-5">
      <div
        v-for="w in store.wallets"
        :key="w.id"
        class="ukiyo-card ukiyo-card-hover p-5 flex flex-col justify-between"
      >
        <div>
          <div class="flex justify-between items-start">
            <span class="px-2.5 py-0.5 rounded text-[11px] font-mono font-medium bg-[#003153] text-[#F0E3CE] border border-[#0D0D15] uppercase">
              {{ w.wallet_type }}
            </span>
            <div class="flex gap-1">
              <button @click="openEditWallet(w)" class="p-1.5 text-[#2A4056] hover:text-[#E85D35] cursor-pointer">
                <Edit2 class="w-4 h-4" />
              </button>
              <button @click="store.deleteWallet(w.id)" class="p-1.5 text-[#2A4056] hover:text-[#E85D35] cursor-pointer">
                <Trash2 class="w-4 h-4" />
              </button>
            </div>
          </div>
          <h3 class="text-lg font-bold text-[#0D0D15] mt-3">{{ w.name }}</h3>
          <p class="text-xs font-mono text-[#2A4056] mt-0.5 tabular-nums">
            Saldo Awal: {{ formatCurrency(w.initial_balance, w.currency || 'IDR') }}
          </p>
        </div>
        <p class="text-2xl font-mono font-semibold text-[#003153] mt-4 tabular-nums">
          {{ formatCurrency(w.current_balance, w.currency || 'IDR') }}
        </p>
      </div>
    </div>

    <!-- Modal Tambah/Edit Dompet (overlay z-200, modal z-300) -->
    <div v-if="showWalletModal" class="fixed inset-0 bg-[#0D0D15]/60 flex items-center justify-center p-4 z-[200]">
      <div class="ukiyo-card p-6 w-full max-w-md max-h-[90dvh] overflow-y-auto space-y-4 z-[300]">
        <h3 class="text-lg font-bold text-[#0D0D15]">{{ editingId ? 'Edit Dompet' : 'Tambah Dompet' }}</h3>
        <form @submit.prevent="submitWallet" class="space-y-3.5">
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Nama Dompet</label>
            <input v-model="walletForm.name" required class="ukiyo-input" placeholder="misal: BCA Utama / GoPay" />
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Tipe</label>
            <select v-model="walletForm.wallet_type" class="ukiyo-input">
              <option value="bank">Rekening Bank</option>
              <option value="cash">Dompet Tunai</option>
              <option value="ewallet">E-Wallet</option>
              <option value="investment">Investasi</option>
              <option value="other">Lainnya</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Saldo Awal</label>
            <input v-model.number="walletForm.initial_balance" type="number" min="0" step="1000" class="ukiyo-input font-mono" />
          </div>
          <div class="flex justify-end gap-2 pt-2">
            <button type="button" @click="showWalletModal = false" class="ukiyo-btn-secondary text-sm">Batal</button>
            <button type="submit" class="ukiyo-btn-primary text-sm">Simpan</button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal Transfer Antar-Dompet -->
    <div v-if="showTransferModal" class="fixed inset-0 bg-[#0D0D15]/60 flex items-center justify-center p-4 z-[200]">
      <div class="ukiyo-card p-6 w-full max-w-md max-h-[90dvh] overflow-y-auto space-y-4 z-[300]">
        <h3 class="text-lg font-bold text-[#0D0D15]">Transfer Antar-Dompet</h3>
        <form @submit.prevent="submitTransfer" class="space-y-3.5">
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Dari Dompet</label>
            <select v-model="transferForm.wallet" required class="ukiyo-input">
              <option value="" disabled>Pilih dompet sumber</option>
              <option v-for="w in store.wallets" :key="w.id" :value="w.id">
                {{ w.name }} ({{ formatCurrency(w.current_balance) }})
              </option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Ke Dompet Tujuan</label>
            <select v-model="transferForm.target_wallet" required class="ukiyo-input">
              <option value="" disabled>Pilih dompet tujuan</option>
              <option v-for="w in store.wallets" :key="w.id" :value="w.id" :disabled="w.id === transferForm.wallet">
                {{ w.name }}
              </option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Nominal</label>
            <input v-model.number="transferForm.amount" type="number" min="1" required class="ukiyo-input font-mono" />
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Tanggal</label>
            <input v-model="transferForm.date" type="date" required class="ukiyo-input font-mono" />
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Catatan</label>
            <input v-model="transferForm.description" class="ukiyo-input" />
          </div>
          <div class="flex justify-end gap-2 pt-2">
            <button type="button" @click="showTransferModal = false" class="ukiyo-btn-secondary text-sm">Batal</button>
            <button type="submit" class="ukiyo-btn-primary text-sm">Kirim Transfer</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
