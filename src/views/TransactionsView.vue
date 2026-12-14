<script setup>
import { ref, computed } from 'vue'
import { Plus, Trash2, Edit2, ArrowLeftRight } from 'lucide-vue-next'
import { useBudgetingStore } from '../stores/budgeting'
import { formatCurrency, todayISO } from '../utils/format'

const store = useBudgetingStore()

const filterType = ref('')
const filterWallet = ref('')
const filterStart = ref('')
const filterEnd = ref('')
const searchQuery = ref('')
const showModal = ref(false)
const editingId = ref(null)

const form = ref({
  transaction_type: 'expense',
  amount: '',
  date: todayISO(),
  description: '',
  wallet: '',
  target_wallet: '',
  category: '',
  budget: '',
})

const filteredList = computed(() =>
  store.transactions.filter((tx) => {
    if (filterType.value && tx.transaction_type !== filterType.value) return false
    if (
      filterWallet.value &&
      tx.wallet !== filterWallet.value &&
      tx.target_wallet !== filterWallet.value
    ) {
      return false
    }
    if (filterStart.value && tx.date < filterStart.value) return false
    if (filterEnd.value && tx.date > filterEnd.value) return false
    if (
      searchQuery.value &&
      !(tx.description || '').toLowerCase().includes(searchQuery.value.toLowerCase())
    ) {
      return false
    }
    return true
  })
)

function walletName(id) {
  return store.wallets.find((w) => w.id === id)?.name || '-'
}

function categoryName(id) {
  return store.categories.find((c) => c.id === id)?.name || '-'
}

function openModal() {
  editingId.value = null
  form.value = {
    transaction_type: 'expense',
    amount: '',
    date: todayISO(),
    description: '',
    wallet: store.wallets[0]?.id || '',
    target_wallet: '',
    category: '',
    budget: '',
  }
  showModal.value = true
}

function openEditModal(tx) {
  editingId.value = tx.id
  form.value = {
    transaction_type: tx.transaction_type,
    amount: Number(tx.amount || 0),
    date: tx.date,
    description: tx.description || '',
    wallet: tx.wallet || '',
    target_wallet: tx.target_wallet || '',
    category: tx.category || '',
    budget: tx.budget || '',
  }
  showModal.value = true
}

async function submitTx() {
  const payload = {
    ...form.value,
    category: form.value.transaction_type === 'transfer' ? null : form.value.category || null,
    budget: form.value.transaction_type === 'expense' ? form.value.budget || null : null,
    target_wallet:
      form.value.transaction_type === 'transfer' ? form.value.target_wallet || null : null,
  }
  await store.saveTransaction(payload, editingId.value)
  showModal.value = false
}
</script>

<template>
  <div class="space-y-6 animate-ukiyo-enter">
    <div class="flex flex-wrap items-end justify-between gap-3 border-b-2 border-[#0D0D15] pb-4">
      <div>
        <h2 class="text-2xl font-bold text-[#0D0D15]">Buku Transaksi</h2>
        <p class="text-sm text-[#2A4056]">Catat pemasukan, pengeluaran, dan transfer (mendukung mode offline)</p>
      </div>

      <button
        @click="openModal"
        :disabled="store.wallets.length === 0"
        class="ukiyo-btn-primary inline-flex items-center gap-1.5 text-sm"
      >
        <Plus class="w-4 h-4" />
        <span>Catat Transaksi</span>
      </button>
    </div>

    <!-- Filters -->
    <div class="ukiyo-card p-3.5 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-2.5">
      <select v-model="filterType" class="ukiyo-input text-sm">
        <option value="">Semua Tipe</option>
        <option value="income">Pendapatan</option>
        <option value="expense">Pengeluaran</option>
        <option value="transfer">Transfer</option>
      </select>
      <select v-model="filterWallet" class="ukiyo-input text-sm">
        <option value="">Semua Dompet</option>
        <option v-for="w in store.wallets" :key="w.id" :value="w.id">{{ w.name }}</option>
      </select>
      <input v-model="filterStart" type="date" aria-label="Tanggal Mulai" class="ukiyo-input font-mono text-sm" />
      <input v-model="filterEnd" type="date" aria-label="Tanggal Selesai" class="ukiyo-input font-mono text-sm" />
      <input
        v-model="searchQuery"
        type="search"
        placeholder="Cari deskripsi..."
        class="ukiyo-input text-sm sm:col-span-2 lg:col-span-1"
      />
    </div>

    <!-- Empty State -->
    <div v-if="filteredList.length === 0" class="ukiyo-card p-10 text-center space-y-3">
      <ArrowLeftRight class="w-10 h-10 text-[#2A4056] mx-auto" />
      <h3 class="text-base font-bold text-[#0D0D15]">Belum Ada Transaksi</h3>
      <p class="text-sm text-[#2A4056] max-w-md mx-auto">
        Mulai catat pemasukan, pengeluaran, atau transfer antar-dompet. Semua catatan tersimpan otomatis saat offline.
      </p>
      <button
        v-if="store.wallets.length > 0"
        @click="openModal"
        class="ukiyo-btn-primary text-sm inline-flex items-center gap-1.5"
      >
        <Plus class="w-4 h-4" />
        <span>Catat Transaksi Pertama</span>
      </button>
    </div>

    <!-- Mobile Phone Card List (< 768px, matches S3 & L2 in desain.pen) -->
    <div v-else class="space-y-3">
      <div class="md:hidden space-y-2.5">
        <div
          v-for="tx in filteredList"
          :key="tx.id"
          class="ukiyo-card p-3.5 flex items-center justify-between gap-2"
        >
          <div class="min-w-0">
            <p class="font-bold text-sm text-[#0D0D15] truncate">
              {{ tx.description || tx.transaction_type }}
            </p>
            <p class="text-[11px] font-mono text-[#2A4056] truncate">
              {{ tx.date }} •
              {{ tx.transaction_type === 'transfer' ? `${walletName(tx.wallet)} → ${walletName(tx.target_wallet)}` : walletName(tx.wallet) }}
            </p>
          </div>
          <div class="flex items-center gap-1.5 shrink-0">
            <span
              class="font-mono text-xs min-[360px]:text-sm font-semibold tabular-nums"
              :class="
                tx.transaction_type === 'income'
                  ? 'text-[#003153]'
                  : tx.transaction_type === 'expense'
                  ? 'text-[#E85D35]'
                  : 'text-[#CC7722]'
              "
            >
              {{ tx.transaction_type === 'income' ? '+' : tx.transaction_type === 'expense' ? '-' : '' }}
              {{ formatCurrency(tx.amount) }}
            </span>
            <button @click="openEditModal(tx)" class="p-1 text-[#2A4056] hover:text-[#003153]" title="Edit">
              <Edit2 class="w-3.5 h-3.5" />
            </button>
            <button @click="store.deleteTransaction(tx.id)" class="p-1 text-[#2A4056] hover:text-[#E85D35]" title="Hapus">
              <Trash2 class="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      <!-- Tablet Woodblock Table Panel (>= 768px, matches TS3, TM3, TL3 in desain.pen) -->
      <div class="hidden md:block ukiyo-card overflow-hidden">
        <div class="overflow-x-auto">
          <table class="w-full text-sm text-left">
            <thead class="bg-[#003153] text-[#F0E3CE] text-xs uppercase tracking-wider border-b-2 border-[#0D0D15]">
              <tr>
                <th class="px-4 py-3.5">Tanggal</th>
                <th class="px-4 py-3.5">Deskripsi</th>
                <th class="px-4 py-3.5">Dompet</th>
                <th class="px-4 py-3.5">Kategori</th>
                <th class="px-4 py-3.5 text-right">Nominal</th>
                <th class="px-4 py-3.5 text-center">Aksi</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-[#2A4056]/30">
              <tr v-for="tx in filteredList" :key="tx.id" class="hover:bg-[#E6D6BC]/50 transition-colors">
                <td class="px-4 py-3 whitespace-nowrap font-mono text-xs text-[#2A4056]">{{ tx.date }}</td>
                <td class="px-4 py-3 font-semibold text-[#0D0D15]">
                  {{ tx.description || tx.transaction_type }}
                </td>
                <td class="px-4 py-3 text-[#2A4056]">
                  <span v-if="tx.transaction_type === 'transfer'">
                    {{ walletName(tx.wallet) }} → {{ walletName(tx.target_wallet) }}
                  </span>
                  <span v-else>{{ walletName(tx.wallet) }}</span>
                </td>
                <td class="px-4 py-3 text-[#2A4056]">
                  {{ tx.transaction_type === 'transfer' ? 'Transfer' : categoryName(tx.category) }}
                </td>
                <td
                  class="px-4 py-3 text-right font-mono font-semibold whitespace-nowrap tabular-nums"
                  :class="
                    tx.transaction_type === 'income'
                      ? 'text-[#003153]'
                      : tx.transaction_type === 'expense'
                      ? 'text-[#E85D35]'
                      : 'text-[#CC7722]'
                  "
                >
                  {{ tx.transaction_type === 'income' ? '+' : tx.transaction_type === 'expense' ? '-' : '' }}
                  {{ formatCurrency(tx.amount) }}
                </td>
                <td class="px-4 py-3 text-center whitespace-nowrap">
                  <button
                    @click="openEditModal(tx)"
                    class="p-1.5 text-[#2A4056] hover:text-[#003153] cursor-pointer"
                    title="Edit"
                  >
                    <Edit2 class="w-4 h-4" />
                  </button>
                  <button
                    @click="store.deleteTransaction(tx.id)"
                    class="p-1.5 text-[#2A4056] hover:text-[#E85D35] cursor-pointer"
                    title="Hapus"
                  >
                    <Trash2 class="w-4 h-4" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- Modal (overlay z-200, modal z-300) -->
    <div v-if="showModal" class="fixed inset-0 bg-[#0D0D15]/60 flex items-center justify-center p-4 z-[200]">
      <div class="ukiyo-card p-6 w-full max-w-md max-h-[90dvh] overflow-y-auto space-y-4 z-[300]">
        <h3 class="text-lg font-bold text-[#0D0D15]">{{ editingId ? 'Edit Transaksi' : 'Catat Transaksi' }}</h3>
        <form @submit.prevent="submitTx" class="space-y-3.5">
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Tipe</label>
            <select v-model="form.transaction_type" class="ukiyo-input">
              <option value="expense">Pengeluaran</option>
              <option value="income">Pendapatan</option>
              <option value="transfer">Transfer Antar-Dompet</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Dompet Sumber</label>
            <select v-model="form.wallet" required class="ukiyo-input">
              <option v-for="w in store.wallets" :key="w.id" :value="w.id">{{ w.name }}</option>
            </select>
          </div>
          <div v-if="form.transaction_type === 'transfer'">
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Dompet Tujuan</label>
            <select v-model="form.target_wallet" required class="ukiyo-input">
              <option value="" disabled>Pilih dompet tujuan</option>
              <option v-for="w in store.wallets" :key="w.id" :value="w.id" :disabled="w.id === form.wallet">
                {{ w.name }}
              </option>
            </select>
          </div>
          <div v-if="form.transaction_type !== 'transfer'">
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Kategori</label>
            <select v-model="form.category" class="ukiyo-input">
              <option value="">Tanpa Kategori</option>
              <option v-for="c in store.categories" :key="c.id" :value="c.id">
                {{ c.name }} ({{ c.category_type }})
              </option>
            </select>
          </div>
          <div v-if="form.transaction_type === 'expense' && store.budgets.length > 0">
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Anggaran (Opsional)</label>
            <select v-model="form.budget" class="ukiyo-input">
              <option value="">Otomatis sesuai Kategori</option>
              <option v-for="b in store.budgets" :key="b.id" :value="b.id">
                {{ b.name }}
              </option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Nominal</label>
            <input v-model.number="form.amount" type="number" min="1" required class="ukiyo-input font-mono" />
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Tanggal</label>
            <input v-model="form.date" type="date" required class="ukiyo-input font-mono" />
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Deskripsi</label>
            <input v-model="form.description" class="ukiyo-input" placeholder="Contoh: Makan siang" />
          </div>
          <div class="flex justify-end gap-2 pt-2">
            <button type="button" @click="showModal = false" class="ukiyo-btn-secondary text-sm">Batal</button>
            <button type="submit" class="ukiyo-btn-primary text-sm">Simpan</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
