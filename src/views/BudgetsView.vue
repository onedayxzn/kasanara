<script setup>
import { ref } from 'vue'
import { Plus, Trash2, Edit2, PieChart } from 'lucide-vue-next'
import { useBudgetingStore } from '../stores/budgeting'
import { formatCurrency, todayISO } from '../utils/format'

const store = useBudgetingStore()

const showCatModal = ref(false)
const catForm = ref({ name: '', category_type: 'expense', color: '#E85D35' })

const showBudgetModal = ref(false)
const editingBudgetId = ref(null)
const budgetForm = ref({
  name: '',
  category: '',
  wallet: '',
  amount_limit: '',
  period: 'monthly',
  start_date: todayISO().slice(0, 8) + '01',
  end_date: todayISO(),
})

function openNewBudget() {
  editingBudgetId.value = null
  budgetForm.value = {
    name: '',
    category: '',
    wallet: '',
    amount_limit: '',
    period: 'monthly',
    start_date: todayISO().slice(0, 8) + '01',
    end_date: todayISO(),
  }
  showBudgetModal.value = true
}

function openEditBudget(b) {
  editingBudgetId.value = b.id
  budgetForm.value = {
    name: b.name,
    category: b.category,
    wallet: b.wallet || '',
    amount_limit: Number(b.amount_limit || 0),
    period: b.period || 'monthly',
    start_date: b.start_date,
    end_date: b.end_date,
  }
  showBudgetModal.value = true
}

async function submitCat() {
  await store.saveCategory(catForm.value)
  catForm.value = { name: '', category_type: 'expense', color: '#E85D35' }
  showCatModal.value = false
}

async function submitBudget() {
  await store.saveBudget(
    {
      ...budgetForm.value,
      wallet: budgetForm.value.wallet || null,
    },
    editingBudgetId.value
  )
  showBudgetModal.value = false
}
</script>

<template>
  <div class="space-y-6 animate-ukiyo-enter">
    <div class="flex flex-wrap items-end justify-between gap-3 border-b-2 border-[#0D0D15] pb-4">
      <div>
        <h2 class="text-2xl font-bold text-[#0D0D15]">Kategori &amp; Multi-Anggaran</h2>
        <p class="text-sm text-[#2A4056]">Atur batas anggaran per dompet atau lintas semua dompet</p>
      </div>
      <div class="flex gap-2.5">
        <button
          @click="showCatModal = true"
          class="ukiyo-btn-secondary inline-flex items-center gap-1.5 text-sm"
        >
          <Plus class="w-4 h-4" />
          <span>Kategori</span>
        </button>
        <button
          @click="openNewBudget"
          :disabled="store.categories.length === 0"
          class="ukiyo-btn-primary inline-flex items-center gap-1.5 text-sm"
        >
          <Plus class="w-4 h-4" />
          <span>Tambah Anggaran</span>
        </button>
      </div>
    </div>

    <!-- Categories -->
    <div class="ukiyo-card p-6">
      <h3 class="text-base font-bold text-[#0D0D15] mb-3">Daftar Kategori</h3>
      <div v-if="store.categories.length === 0" class="text-sm text-[#2A4056]">
        Belum ada kategori. Tambahkan kategori terlebih dahulu sebelum membuat anggaran.
      </div>
      <div v-else class="flex flex-wrap gap-2.5">
        <div
          v-for="c in store.categories"
          :key="c.id"
          class="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg border border-[#0D0D15] bg-[#F0E3CE] text-sm"
        >
          <span class="w-3 h-3 rounded-sm border border-[#0D0D15]" :style="{ backgroundColor: c.color }" />
          <span class="font-semibold text-[#0D0D15]">{{ c.name }}</span>
          <span class="text-xs font-mono text-[#2A4056]">({{ c.category_type }})</span>
          <button @click="store.deleteCategory(c.id)" class="text-[#2A4056] hover:text-[#E85D35] cursor-pointer">
            <Trash2 class="w-3.5 h-3.5" />
          </button>
        </div>
      </div>
    </div>

    <!-- Budgets Empty State -->
    <div v-if="store.budgetProgressList.length === 0" class="ukiyo-card p-10 text-center space-y-3">
      <PieChart class="w-10 h-10 text-[#2A4056] mx-auto" />
      <h3 class="text-base font-bold text-[#0D0D15]">Belum Ada Anggaran</h3>
      <p class="text-sm text-[#2A4056] max-w-md mx-auto">
        Buat batas anggaran bulanan atau tahunan untuk mengontrol pengeluaran pada dompet tertentu maupun seluruh dompet.
      </p>
      <button
        v-if="store.categories.length > 0"
        @click="showBudgetModal = true"
        class="ukiyo-btn-primary text-sm inline-flex items-center gap-1.5"
      >
        <Plus class="w-4 h-4" />
        <span>Buat Anggaran Pertama</span>
      </button>
    </div>

    <!-- Budgets 2-Column Grid -->
    <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-5">
      <div
        v-for="b in store.budgetProgressList"
        :key="b.id"
        class="ukiyo-card ukiyo-card-hover p-5 space-y-3"
      >
        <div class="flex justify-between items-start">
          <div>
            <h3 class="font-bold text-[#0D0D15] text-base">{{ b.name }}</h3>
            <p class="text-xs font-mono text-[#2A4056] mt-0.5">
              {{ b.category_name }} • {{ b.wallet_name }} • {{ b.start_date }} s/d {{ b.end_date }}
            </p>
          </div>
          <div class="flex gap-1">
            <button @click="openEditBudget(b)" class="p-1 text-[#2A4056] hover:text-[#003153] cursor-pointer" title="Edit">
              <Edit2 class="w-4 h-4" />
            </button>
            <button @click="store.deleteBudget(b.id)" class="p-1 text-[#2A4056] hover:text-[#E85D35] cursor-pointer" title="Hapus">
              <Trash2 class="w-4 h-4" />
            </button>
          </div>
        </div>

        <div class="flex flex-wrap justify-between gap-2 text-xs font-mono tabular-nums">
          <span class="text-[#2A4056]">Terpakai: <b class="text-[#0D0D15]">{{ formatCurrency(b.spent_amount) }}</b></span>
          <span :class="b.remaining_amount < 0 ? 'text-[#E85D35]' : 'text-[#003153]'">
            {{ b.remaining_amount < 0 ? 'Melebihi' : 'Sisa' }}:
            <b>{{ formatCurrency(Math.abs(b.remaining_amount)) }}</b>
          </span>
          <span class="text-[#2A4056]">Batas: <b class="text-[#0D0D15]">{{ formatCurrency(b.amount_limit) }}</b></span>
        </div>

        <div class="w-full h-3 bg-[#E6D6BC] border border-[#0D0D15] rounded-md overflow-hidden">
          <div
            class="h-full transition-all duration-300"
            :class="
              b.usage_percentage >= 90
                ? 'bg-[#E85D35]'
                : b.usage_percentage >= 70
                ? 'bg-[#CC7722]'
                : 'bg-[#003153]'
            "
            :style="{ width: `${b.usage_percentage}%` }"
          />
        </div>
      </div>
    </div>

    <!-- Modal Kategori -->
    <div v-if="showCatModal" class="fixed inset-0 bg-[#0D0D15]/60 flex items-center justify-center p-4 z-[200]">
      <div class="ukiyo-card p-6 w-full max-w-sm space-y-4 z-[300]">
        <h3 class="text-lg font-bold text-[#0D0D15]">Tambah Kategori</h3>
        <form @submit.prevent="submitCat" class="space-y-3.5">
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Nama Kategori</label>
            <input v-model="catForm.name" required class="ukiyo-input" placeholder="Makanan / Transport / Gaji" />
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Tipe</label>
            <select v-model="catForm.category_type" class="ukiyo-input">
              <option value="expense">Pengeluaran</option>
              <option value="income">Pendapatan</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Warna Grafik</label>
            <input v-model="catForm.color" type="color" class="w-full h-10 rounded-lg border border-[#0D0D15] bg-[#FBF6EC] cursor-pointer" />
          </div>
          <div class="flex justify-end gap-2 pt-2">
            <button type="button" @click="showCatModal = false" class="ukiyo-btn-secondary text-sm">Batal</button>
            <button type="submit" class="ukiyo-btn-primary text-sm">Simpan</button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal Anggaran -->
    <div v-if="showBudgetModal" class="fixed inset-0 bg-[#0D0D15]/60 flex items-center justify-center p-4 z-[200]">
      <div class="ukiyo-card p-6 w-full max-w-md max-h-[90dvh] overflow-y-auto space-y-4 z-[300]">
        <h3 class="text-lg font-bold text-[#0D0D15]">{{ editingBudgetId ? 'Edit Anggaran' : 'Tambah Anggaran' }}</h3>
        <form @submit.prevent="submitBudget" class="space-y-3.5">
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Nama Anggaran</label>
            <input v-model="budgetForm.name" required class="ukiyo-input" placeholder="Anggaran Makan Desember" />
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Kategori</label>
            <select v-model="budgetForm.category" required class="ukiyo-input">
              <option value="" disabled>Pilih kategori</option>
              <option v-for="c in store.categories" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Cakupan Dompet (Opsional)</label>
            <select v-model="budgetForm.wallet" class="ukiyo-input">
              <option value="">Semua Dompet (Lintas Sumber)</option>
              <option v-for="w in store.wallets" :key="w.id" :value="w.id">{{ w.name }}</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-[#0D0D15] mb-1">Batas Anggaran</label>
            <input v-model.number="budgetForm.amount_limit" type="number" min="1" required class="ukiyo-input font-mono" />
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-sm font-medium text-[#0D0D15] mb-1">Mulai</label>
              <input v-model="budgetForm.start_date" type="date" required class="ukiyo-input font-mono" />
            </div>
            <div>
              <label class="block text-sm font-medium text-[#0D0D15] mb-1">Selesai</label>
              <input v-model="budgetForm.end_date" type="date" required class="ukiyo-input font-mono" />
            </div>
          </div>
          <div class="flex justify-end gap-2 pt-2">
            <button type="button" @click="showBudgetModal = false" class="ukiyo-btn-secondary text-sm">Batal</button>
            <button type="submit" class="ukiyo-btn-primary text-sm">Simpan</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
