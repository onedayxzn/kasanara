<script setup>
import { ref, computed } from 'vue'
import { Bell, Plus, CheckCircle2, Trash2, Edit2, CalendarClock } from 'lucide-vue-next'
import { useBudgetingStore } from '../stores/budgeting'
import { formatCurrency, todayISO } from '../utils/format'

const store = useBudgetingStore()

const activeTab = ref('unpaid') // unpaid | paid
const showModal = ref(false)
const editingId = ref(null)
const formError = ref('')

const billForm = ref({
  title: '',
  amount: '',
  due_date: todayISO(),
  frequency: 'monthly',
  remind_days_before: 1,
  wallet: '',
  category: '',
  notes: '',
})

const showPayModal = ref(false)
const payingBill = ref(null)
const payWalletId = ref('')
const payDate = ref(todayISO())
const payError = ref('')

const frequencyLabels = {
  once: 'Sekali Bayar',
  weekly: 'Mingguan',
  monthly: 'Bulanan',
  yearly: 'Tahunan',
}

const reminderLabels = {
  0: 'Hari H (09:00)',
  1: 'H-1 (1 hari sebelum)',
  3: 'H-3 (3 hari sebelum)',
  7: 'H-7 (7 hari sebelum)',
}

const expenseCategories = computed(() =>
  store.categories.filter((c) => c.category_type === 'expense')
)

const paidBills = computed(() =>
  store.bills
    .filter((b) => b.is_paid)
    .map((b) => {
      const cat = store.categories.find((c) => c.id === b.category)
      const wal = store.wallets.find((w) => w.id === b.wallet)
      return {
        ...b,
        category_name: cat?.name || '-',
        wallet_name: wal?.name || '-',
      }
    })
)

const totalUnpaidAmount = computed(() =>
  store.upcomingBills.reduce((acc, b) => acc + Number(b.amount || 0), 0)
)

function urgencyBadge(bill) {
  if (bill.urgency === 'overdue') {
    return {
      text: `Telat ${Math.abs(bill.days_left)} hari`,
      cls: 'bg-vermilion text-washi border-sumi',
    }
  }
  if (bill.urgency === 'due_today') {
    return {
      text: 'Jatuh Tempo Hari Ini',
      cls: 'bg-ochre text-sumi border-sumi',
    }
  }
  if (bill.urgency === 'due_soon') {
    return {
      text: `${bill.days_left} hari lagi`,
      cls: 'bg-ochre/30 text-sumi border-sumi',
    }
  }
  return {
    text: `${bill.days_left} hari lagi`,
    cls: 'bg-washi-light text-indigo-ink border-sumi',
  }
}

function openNew() {
  editingId.value = null
  formError.value = ''
  billForm.value = {
    title: '',
    amount: '',
    due_date: todayISO(),
    frequency: 'monthly',
    remind_days_before: 1,
    wallet: store.wallets[0]?.id || '',
    category: expenseCategories.value[0]?.id || '',
    notes: '',
  }
  showModal.value = true
}

function openEdit(b) {
  editingId.value = b.id
  formError.value = ''
  billForm.value = {
    title: b.title || '',
    amount: Number(b.amount || 0),
    due_date: b.due_date || todayISO(),
    frequency: b.frequency || 'monthly',
    remind_days_before: Number(b.remind_days_before ?? 1),
    wallet: b.wallet || '',
    category: b.category || '',
    notes: b.notes || '',
  }
  showModal.value = true
}

async function submitBill() {
  formError.value = ''
  if (!billForm.value.title.trim()) {
    formError.value = 'Nama tagihan wajib diisi.'
    return
  }
  if (Number(billForm.value.amount) <= 0) {
    formError.value = 'Nominal harus lebih dari 0.'
    return
  }
  await store.saveBill(
    {
      ...billForm.value,
      title: billForm.value.title.trim(),
    },
    editingId.value
  )
  showModal.value = false
}

function openPay(bill) {
  payingBill.value = bill
  payWalletId.value = bill.wallet || store.wallets[0]?.id || ''
  payDate.value = todayISO()
  payError.value = ''
  showPayModal.value = true
}

async function confirmPay() {
  payError.value = ''
  if (!payWalletId.value) {
    payError.value = 'Pilih dompet untuk membayar tagihan.'
    return
  }
  try {
    await store.payBill(payingBill.value, {
      walletId: payWalletId.value,
      paidDate: payDate.value,
    })
    showPayModal.value = false
  } catch (err) {
    payError.value = err.message || 'Gagal memproses pembayaran.'
  }
}

async function removeBill(id) {
  if (!confirm('Hapus pengingat tagihan ini?')) return
  await store.deleteBill(id)
}
</script>

<template>
  <div class="space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold text-sumi flex items-center gap-2">
          <Bell class="w-6 h-6 text-vermilion" /> Pengingat Tagihan
        </h1>
        <p class="text-sm text-indigo-ink">
          Jadwalkan tagihan rutin dan terima notifikasi lokal sebelum jatuh tempo.
        </p>
      </div>
      <button
        @click="openNew"
        class="ukiyo-btn px-4 py-2 bg-vermilion text-washi flex items-center gap-1.5 text-sm"
      >
        <Plus class="w-4 h-4" /> Tambah Tagihan
      </button>
    </div>

    <!-- Summary Card -->
    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
      <div class="ukiyo-card p-4 flex items-center justify-between">
        <div>
          <p class="text-xs font-mono uppercase tracking-wider text-indigo-ink">
            Tagihan Aktif Belum Bayar
          </p>
          <p class="text-2xl font-bold font-mono text-sumi mt-1">
            {{ formatCurrency(totalUnpaidAmount) }}
          </p>
        </div>
        <div class="text-right">
          <span class="text-xs font-mono px-2.5 py-1 rounded border border-sumi bg-washi-light text-sumi">
            {{ store.upcomingBills.length }} Tagihan
          </span>
        </div>
      </div>

      <div class="ukiyo-card p-4 flex items-center justify-between">
        <div>
          <p class="text-xs font-mono uppercase tracking-wider text-indigo-ink">
            Segera / Jatuh Tempo (&le; 3 Hari)
          </p>
          <p class="text-2xl font-bold font-mono text-vermilion mt-1">
            {{ store.dueBillsCount }} Tagihan
          </p>
        </div>
        <CalendarClock class="w-8 h-8 text-prussian shrink-0" />
      </div>
    </div>

    <!-- Tabs -->
    <div class="flex gap-2">
      <button
        @click="activeTab = 'unpaid'"
        class="px-4 py-2 rounded-lg text-sm font-medium border-2 border-sumi cursor-pointer transition"
        :class="activeTab === 'unpaid' ? 'bg-prussian text-washi' : 'bg-washi-light text-sumi'"
      >
        Belum Bayar ({{ store.upcomingBills.length }})
      </button>
      <button
        @click="activeTab = 'paid'"
        class="px-4 py-2 rounded-lg text-sm font-medium border-2 border-sumi cursor-pointer transition"
        :class="activeTab === 'paid' ? 'bg-prussian text-washi' : 'bg-washi-light text-sumi'"
      >
        Lunas ({{ paidBills.length }})
      </button>
    </div>

    <!-- Unpaid List -->
    <div v-if="activeTab === 'unpaid'" class="space-y-3">
      <div v-if="!store.upcomingBills.length" class="ukiyo-card p-8 text-center text-indigo-ink text-sm">
        Belum ada tagihan aktif. Klik <strong>Tambah Tagihan</strong> untuk membuat pengingat.
      </div>

      <div
        v-for="bill in store.upcomingBills"
        :key="bill.id"
        class="ukiyo-card p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
      >
        <div class="space-y-1 min-w-0">
          <div class="flex flex-wrap items-center gap-2">
            <h3 class="font-bold text-base text-sumi truncate">{{ bill.title }}</h3>
            <span
              class="text-[11px] font-mono px-2 py-0.5 rounded border"
              :class="urgencyBadge(bill).cls"
            >
              {{ urgencyBadge(bill).text }}
            </span>
          </div>
          <p class="text-xs font-mono text-indigo-ink">
            Jatuh tempo: {{ bill.due_date }} &bull; {{ frequencyLabels[bill.frequency] || bill.frequency }}
            <span v-if="bill.wallet_name !== '-'"> &bull; {{ bill.wallet_name }}</span>
          </p>
          <p v-if="bill.notes" class="text-xs text-indigo-ink/80 truncate">{{ bill.notes }}</p>
        </div>

        <div class="flex items-center justify-between sm:justify-end gap-3 shrink-0">
          <p class="font-mono font-bold text-lg text-vermilion">
            {{ formatCurrency(bill.amount) }}
          </p>
          <button
            @click="openPay(bill)"
            class="ukiyo-btn px-3 py-1.5 bg-prussian text-washi text-xs flex items-center gap-1"
          >
            <CheckCircle2 class="w-3.5 h-3.5" /> Bayar
          </button>
          <button @click="openEdit(bill)" class="p-1.5 text-indigo-ink hover:text-sumi cursor-pointer" title="Edit">
            <Edit2 class="w-4 h-4" />
          </button>
          <button @click="removeBill(bill.id)" class="p-1.5 text-indigo-ink hover:text-vermilion cursor-pointer" title="Hapus">
            <Trash2 class="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>

    <!-- Paid List -->
    <div v-else class="space-y-3">
      <div v-if="!paidBills.length" class="ukiyo-card p-8 text-center text-indigo-ink text-sm">
        Belum ada tagihan sekali bayar yang selesai dilunasi.
      </div>
      <div
        v-for="bill in paidBills"
        :key="bill.id"
        class="ukiyo-card p-4 flex items-center justify-between gap-4 opacity-85"
      >
        <div class="space-y-1 min-w-0">
          <div class="flex items-center gap-2">
            <h3 class="font-bold text-base text-sumi truncate">{{ bill.title }}</h3>
            <span class="text-[11px] font-mono px-2 py-0.5 rounded border border-sumi bg-prussian/15 text-prussian">
              Lunas
            </span>
          </div>
          <p class="text-xs font-mono text-indigo-ink">
            Jatuh tempo: {{ bill.due_date }} &bull; {{ bill.wallet_name }}
          </p>
        </div>
        <div class="flex items-center gap-3 shrink-0">
          <p class="font-mono font-bold text-base text-sumi">{{ formatCurrency(bill.amount) }}</p>
          <button @click="removeBill(bill.id)" class="p-1.5 text-indigo-ink hover:text-vermilion cursor-pointer" title="Hapus">
            <Trash2 class="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>

    <!-- Modal Add/Edit Bill -->
    <div v-if="showModal" class="fixed inset-0 bg-sumi/60 flex items-center justify-center p-4 z-200">
      <div class="ukiyo-card p-6 w-full max-w-md max-h-[90dvh] overflow-y-auto space-y-4 z-300">
        <h2 class="text-lg font-bold text-sumi">
          {{ editingId ? 'Edit Tagihan' : 'Tambah Pengingat Tagihan' }}
        </h2>

        <form @submit.prevent="submitBill" class="space-y-3">
          <div>
            <label class="block text-xs font-mono uppercase mb-1 text-sumi">Nama Tagihan</label>
            <input v-model="billForm.title" required placeholder="Contoh: Listrik PLN / Kos" class="ukiyo-input" />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-mono uppercase mb-1 text-sumi">Nominal (Rp)</label>
              <input v-model="billForm.amount" type="number" min="1" step="any" required class="ukiyo-input font-mono" />
            </div>
            <div>
              <label class="block text-xs font-mono uppercase mb-1 text-sumi">Jatuh Tempo</label>
              <input v-model="billForm.due_date" type="date" required class="ukiyo-input font-mono" />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-mono uppercase mb-1 text-sumi">Frekuensi</label>
              <select v-model="billForm.frequency" class="ukiyo-input">
                <option value="monthly">Bulanan</option>
                <option value="weekly">Mingguan</option>
                <option value="yearly">Tahunan</option>
                <option value="once">Sekali Bayar</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-mono uppercase mb-1 text-sumi">Pengingat</label>
              <select v-model.number="billForm.remind_days_before" class="ukiyo-input">
                <option v-for="(label, val) in reminderLabels" :key="val" :value="Number(val)">
                  {{ label }}
                </option>
              </select>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-mono uppercase mb-1 text-sumi">Dompet Default</label>
              <select v-model="billForm.wallet" class="ukiyo-input">
                <option value="">Pilih saat bayar</option>
                <option v-for="w in store.wallets" :key="w.id" :value="w.id">{{ w.name }}</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-mono uppercase mb-1 text-sumi">Kategori</label>
              <select v-model="billForm.category" class="ukiyo-input">
                <option value="">Tanpa kategori</option>
                <option v-for="c in expenseCategories" :key="c.id" :value="c.id">{{ c.name }}</option>
              </select>
            </div>
          </div>

          <div>
            <label class="block text-xs font-mono uppercase mb-1 text-sumi">Catatan (Opsional)</label>
            <input v-model="billForm.notes" placeholder="ID Pelanggan / Nomor VA" class="ukiyo-input" />
          </div>

          <p v-if="formError" class="text-xs text-vermilion font-medium">{{ formError }}</p>

          <div class="flex justify-end gap-2 pt-2">
            <button type="button" @click="showModal = false" class="ukiyo-btn px-4 py-2 bg-washi text-sm">
              Batal
            </button>
            <button type="submit" class="ukiyo-btn px-4 py-2 bg-vermilion text-washi text-sm">
              Simpan
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal Pay Bill -->
    <div v-if="showPayModal && payingBill" class="fixed inset-0 bg-sumi/60 flex items-center justify-center p-4 z-200">
      <div class="ukiyo-card p-6 w-full max-w-sm space-y-4 z-300">
        <h2 class="text-lg font-bold text-sumi">Bayar Tagihan</h2>
        <div class="p-3 rounded-lg border border-sumi bg-washi-light space-y-1">
          <p class="font-bold text-sumi">{{ payingBill.title }}</p>
          <p class="font-mono text-lg font-bold text-vermilion">
            {{ formatCurrency(payingBill.amount) }}
          </p>
          <p class="text-xs font-mono text-indigo-ink">
            {{
              payingBill.frequency === 'once'
                ? 'Akan ditandai lunas setelah dibayar.'
                : `Jatuh tempo otomatis diperpanjang (${frequencyLabels[payingBill.frequency]}).`
            }}
          </p>
        </div>

        <form @submit.prevent="confirmPay" class="space-y-3">
          <div>
            <label class="block text-xs font-mono uppercase mb-1 text-sumi">Bayar dari Dompet</label>
            <select v-model="payWalletId" required class="ukiyo-input">
              <option value="" disabled>Pilih Dompet</option>
              <option v-for="w in store.wallets" :key="w.id" :value="w.id">
                {{ w.name }} ({{ formatCurrency(w.current_balance) }})
              </option>
            </select>
          </div>
          <div>
            <label class="block text-xs font-mono uppercase mb-1 text-sumi">Tanggal Bayar</label>
            <input v-model="payDate" type="date" required class="ukiyo-input font-mono" />
          </div>

          <p v-if="payError" class="text-xs text-vermilion font-medium">{{ payError }}</p>

          <div class="flex justify-end gap-2 pt-2">
            <button type="button" @click="showPayModal = false" class="ukiyo-btn px-4 py-2 bg-washi text-sm">
              Batal
            </button>
            <button type="submit" class="ukiyo-btn px-4 py-2 bg-prussian text-washi text-sm">
              Konfirmasi Bayar
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
