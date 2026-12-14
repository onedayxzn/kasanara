<script setup>
import { ref, computed } from 'vue'
import { Doughnut, Bar } from 'vue-chartjs'
import {
  Chart as ChartJS,
  Title,
  Tooltip,
  Legend,
  ArcElement,
  BarElement,
  CategoryScale,
  LinearScale,
} from 'chart.js'
import { Wallet, TrendingUp, TrendingDown, PieChart, Bell } from 'lucide-vue-next'
import { useBudgetingStore } from '../stores/budgeting'
import { formatCurrency } from '../utils/format'

ChartJS.register(Title, Tooltip, Legend, ArcElement, BarElement, CategoryScale, LinearScale)

const store = useBudgetingStore()

const selectedWallet = ref('')
const startDate = ref('')
const endDate = ref('')

const dueSoonBills = computed(() =>
  store.upcomingBills.filter((b) => b.days_left <= 7).slice(0, 3)
)

const ukiyoChartPalette = ['#E85D35', '#003153', '#CC7722', '#2A4056', '#7A5C3E']

const filteredTransactions = computed(() =>
  store.transactions.filter((tx) => {
    if (
      selectedWallet.value &&
      tx.wallet !== selectedWallet.value &&
      tx.target_wallet !== selectedWallet.value
    ) {
      return false
    }
    if (startDate.value && tx.date < startDate.value) return false
    if (endDate.value && tx.date > endDate.value) return false
    return true
  })
)

const totalIncome = computed(() =>
  filteredTransactions.value
    .filter((t) => t.transaction_type === 'income')
    .reduce((acc, t) => acc + Number(t.amount || 0), 0)
)

const totalExpense = computed(() =>
  filteredTransactions.value
    .filter((t) => t.transaction_type === 'expense')
    .reduce((acc, t) => acc + Number(t.amount || 0), 0)
)

const doughnutData = computed(() => {
  const map = new Map()
  let idx = 0
  for (const tx of filteredTransactions.value) {
    if (tx.transaction_type !== 'expense') continue
    const cat = store.categories.find((c) => c.id === tx.category)
    const label = cat?.name || tx.category_name || 'Lainnya'
    const fallbackColor = ukiyoChartPalette[idx % ukiyoChartPalette.length]
    const color = cat?.color || fallbackColor
    const prev = map.get(label) || { total: 0, color }
    prev.total += Number(tx.amount || 0)
    map.set(label, prev)
    idx++
  }
  const labels = Array.from(map.keys())
  return {
    labels: labels.length ? labels : ['Belum ada pengeluaran'],
    datasets: [
      {
        data: labels.length ? labels.map((l) => map.get(l).total) : [1],
        backgroundColor: labels.length ? labels.map((l) => map.get(l).color) : ['#E6D6BC'],
        borderColor: '#0D0D15',
        borderWidth: 1.5,
      },
    ],
  }
})

const barData = computed(() => ({
  labels: ['Pemasukan', 'Pengeluaran', 'Arus Bersih'],
  datasets: [
    {
      label: 'Arus Kas (IDR)',
      data: [totalIncome.value, totalExpense.value, totalIncome.value - totalExpense.value],
      backgroundColor: ['#003153', '#E85D35', '#CC7722'],
      borderColor: '#0D0D15',
      borderWidth: 1.5,
      borderRadius: 6,
    },
  ],
}))
</script>

<template>
  <div class="space-y-8 animate-ukiyo-enter">
    <!-- Header & Filters -->
    <div class="flex flex-col lg:flex-row lg:items-end lg:justify-between gap-4 border-b-2 border-sumi pb-4">
      <div>
        <h2 class="text-2xl font-bold text-sumi tracking-tight">Dashboard Keuangan</h2>
        <p class="text-sm text-indigo-ink">
          Ringkasan arus kas real-time • Tersedia offline &amp; tersinkron ke Google Sheets
        </p>
      </div>

      <div class="grid grid-cols-1 min-[420px]:grid-cols-3 gap-2 lg:w-auto">
        <select v-model="selectedWallet" class="ukiyo-input text-xs min-[360px]:text-sm">
          <option value="">Semua Dompet</option>
          <option v-for="w in store.wallets" :key="w.id" :value="w.id">{{ w.name }}</option>
        </select>
        <input v-model="startDate" type="date" aria-label="Tanggal Mulai" class="ukiyo-input font-mono text-xs min-[360px]:text-sm" />
        <input v-model="endDate" type="date" aria-label="Tanggal Selesai" class="ukiyo-input font-mono text-xs min-[360px]:text-sm" />
      </div>
    </div>

    <!-- Due Bills Banner -->
    <div
      v-if="dueSoonBills.length"
      class="ukiyo-card p-4 border-2 border-sumi bg-ochre/15 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
    >
      <div class="flex items-start gap-3 min-w-0">
        <div class="w-9 h-9 rounded-lg bg-vermilion text-washi border border-sumi flex items-center justify-center shrink-0">
          <Bell class="w-4 h-4" />
        </div>
        <div class="min-w-0">
          <p class="text-sm font-bold text-sumi">
            {{ dueSoonBills.length }} Tagihan Segera Jatuh Tempo
          </p>
          <p class="text-xs font-mono text-indigo-ink truncate">
            {{ dueSoonBills.map((b) => `${b.title} (${b.days_left < 0 ? 'Telat' : b.days_left === 0 ? 'Hari ini' : `H-${b.days_left}`})`).join(' • ') }}
          </p>
        </div>
      </div>
      <router-link
        to="/bills"
        class="ukiyo-btn px-3 py-1.5 bg-prussian text-washi text-xs text-center shrink-0"
      >
        Lihat &amp; Bayar
      </router-link>
    </div>

    <!-- Asymmetric Summary Panel (No 3-equal-columns) -->
    <div class="grid grid-cols-1 lg:grid-cols-12 gap-5">
      <!-- Primary Focal Panel: Total Saldo -->
      <div class="lg:col-span-7 bg-prussian text-washi border-2 border-sumi rounded-lg p-6 shadow-[4px_4px_0px_#0D0D15] flex flex-col justify-between">
        <div class="flex items-center justify-between">
          <span class="text-xs font-mono uppercase tracking-widest text-washi/80">
            Total Saldo Seluruh Dompet
          </span>
          <div class="w-9 h-9 rounded-lg bg-vermilion border border-sumi flex items-center justify-center">
            <Wallet class="w-4 h-4 text-washi" />
          </div>
        </div>
        <div class="mt-6">
          <p class="text-2xl min-[360px]:text-3xl sm:text-4xl font-mono font-semibold tracking-tight tabular-nums break-words">
            {{ formatCurrency(store.totalBalance) }}
          </p>
          <p class="text-xs text-washi/75 mt-2">
            Tersebar di <span class="font-mono font-semibold">{{ store.wallets.length }}</span> dompet aktif
          </p>
        </div>
      </div>

      <!-- Secondary Stacked Panels: Pemasukan & Pengeluaran -->
      <div class="lg:col-span-5 grid grid-cols-1 gap-4">
        <div class="ukiyo-card p-5 flex items-center justify-between">
          <div>
            <p class="text-xs font-semibold uppercase tracking-wider text-indigo-ink">Total Pemasukan</p>
            <p class="text-2xl font-mono font-semibold text-prussian mt-1 tabular-nums">
              {{ formatCurrency(totalIncome) }}
            </p>
          </div>
          <div class="w-10 h-10 rounded-lg bg-prussian text-washi border border-sumi flex items-center justify-center">
            <TrendingUp class="w-5 h-5" />
          </div>
        </div>

        <div class="ukiyo-card p-5 flex items-center justify-between">
          <div>
            <p class="text-xs font-semibold uppercase tracking-wider text-indigo-ink">Total Pengeluaran</p>
            <p class="text-2xl font-mono font-semibold text-vermilion mt-1 tabular-nums">
              {{ formatCurrency(totalExpense) }}
            </p>
          </div>
          <div class="w-10 h-10 rounded-lg bg-vermilion text-washi border border-sumi flex items-center justify-center">
            <TrendingDown class="w-5 h-5" />
          </div>
        </div>
      </div>
    </div>

    <!-- Multi-Wallet Balances (2-column panel grid) -->
    <div class="ukiyo-card p-6">
      <div class="flex items-center justify-between mb-4">
        <h3 class="text-base font-bold text-sumi">Saldo per Dompet</h3>
        <router-link to="/wallets" class="text-xs font-semibold text-vermilion hover:underline">
          Kelola Dompet
        </router-link>
      </div>

      <div v-if="store.wallets.length === 0" class="py-8 text-center space-y-3">
        <Wallet class="w-8 h-8 text-indigo-ink mx-auto" />
        <p class="text-sm text-indigo-ink">Belum ada dompet yang tercatat.</p>
        <router-link to="/wallets" class="ukiyo-btn-primary inline-block text-xs">
          Tambah Dompet Pertama
        </router-link>
      </div>

      <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-3.5">
        <div
          v-for="w in store.wallets"
          :key="w.id"
          class="p-4 rounded-lg bg-washi border border-sumi flex items-center justify-between"
        >
          <div>
            <span class="text-[11px] font-mono uppercase px-2 py-0.5 rounded bg-indigo-ink text-washi">
              {{ w.wallet_type }}
            </span>
            <p class="font-bold text-sumi mt-1.5">{{ w.name }}</p>
          </div>
          <p class="text-lg font-mono font-semibold text-prussian tabular-nums">
            {{ formatCurrency(w.current_balance, w.currency || 'IDR') }}
          </p>
        </div>
      </div>
    </div>

    <!-- Charts -->
    <div class="grid grid-cols-1 lg:grid-cols-12 gap-6">
      <div class="lg:col-span-5 ukiyo-card p-6">
        <h3 class="text-base font-bold text-sumi mb-4">Pengeluaran per Kategori</h3>
        <div class="h-64 flex items-center justify-center">
          <Doughnut :data="doughnutData" :options="{ maintainAspectRatio: false }" />
        </div>
      </div>

      <div class="lg:col-span-7 ukiyo-card p-6">
        <h3 class="text-base font-bold text-sumi mb-4">Perbandingan Arus Kas</h3>
        <div class="h-64">
          <Bar :data="barData" :options="{ maintainAspectRatio: false }" />
        </div>
      </div>
    </div>

    <!-- Multi-Budget Progress -->
    <div class="ukiyo-card p-6">
      <div class="flex items-center justify-between mb-4">
        <h3 class="text-base font-bold text-sumi">Progres Multi-Anggaran</h3>
        <router-link to="/budgets" class="text-xs font-semibold text-vermilion hover:underline">
          Atur Anggaran
        </router-link>
      </div>

      <div v-if="store.budgetProgressList.length === 0" class="py-8 text-center space-y-3">
        <PieChart class="w-8 h-8 text-indigo-ink mx-auto" />
        <p class="text-sm text-indigo-ink">Belum ada target anggaran yang dibuat.</p>
        <router-link to="/budgets" class="ukiyo-btn-secondary inline-block text-xs">
          Buat Anggaran
        </router-link>
      </div>

      <div v-else class="space-y-4">
        <div v-for="b in store.budgetProgressList" :key="b.id" class="space-y-1.5">
          <div class="flex flex-wrap justify-between text-sm gap-2">
            <span class="font-semibold text-sumi">
              {{ b.name }}
              <span class="text-xs font-normal text-indigo-ink">({{ b.wallet_name }})</span>
            </span>
            <span class="font-mono text-xs text-sumi tabular-nums">
              {{ formatCurrency(b.spent_amount) }} / {{ formatCurrency(b.amount_limit) }}
              ({{ b.usage_percentage }}%) •
              <b :class="b.remaining_amount < 0 ? 'text-vermilion' : 'text-prussian'">
                {{ b.remaining_amount < 0 ? 'Melebihi' : 'Sisa' }} {{ formatCurrency(Math.abs(b.remaining_amount)) }}
              </b>
            </span>
          </div>
          <div class="w-full h-3 bg-[#E6D6BC] border border-sumi rounded-md overflow-hidden">
            <div
              class="h-full transition-all duration-300"
              :class="
                b.usage_percentage >= 90
                  ? 'bg-vermilion'
                  : b.usage_percentage >= 70
                  ? 'bg-ochre'
                  : 'bg-prussian'
              "
              :style="{ width: `${b.usage_percentage}%` }"
            />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
