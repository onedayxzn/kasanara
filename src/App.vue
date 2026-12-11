<script setup>
import { onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import {
  LayoutDashboard,
  Wallet,
  ArrowLeftRight,
  PieChart,
  RefreshCw,
  Wifi,
  WifiOff,
  Landmark,
} from 'lucide-vue-next'
import { useBudgetingStore } from './stores/budgeting'

const store = useBudgetingStore()
const route = useRoute()

const navItems = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/wallets', label: 'Dompet', icon: Wallet },
  { to: '/transactions', label: 'Transaksi', icon: ArrowLeftRight },
  { to: '/budgets', label: 'Anggaran', icon: PieChart },
  { to: '/sheets', label: 'Google Sheets', icon: RefreshCw },
]

const syncBadge = computed(() => {
  if (!store.isOnline || store.syncState === 'offline') {
    return {
      text: `Offline (${store.pendingCount})`,
      cls: 'bg-[#CC7722]/20 text-[#0D0D15] border-[#0D0D15]',
      offline: true,
    }
  }
  if (store.syncState === 'syncing') {
    return {
      text: 'Menyinkronkan...',
      cls: 'bg-[#2A4056] text-[#F0E3CE] border-[#0D0D15]',
      offline: false,
    }
  }
  if (store.syncState === 'error') {
    return {
      text: `Sync Error (${store.pendingCount})`,
      cls: 'bg-[#E85D35] text-[#F0E3CE] border-[#0D0D15]',
      offline: false,
    }
  }
  return {
    text: store.pendingCount > 0 ? `Antrean (${store.pendingCount})` : 'Online & Synced',
    cls: 'bg-[#F7EFE1] text-[#003153] border-[#0D0D15]',
    offline: false,
  }
})

onMounted(async () => {
  await store.initNetworkWatcher()
  await store.loadFromLocal()
  if (store.isOnline) {
    await store.syncNow()
  }
})
</script>

<template>
  <div class="min-h-[100dvh] flex flex-col md:flex-row washi-bg">
    <!-- Desktop Sidebar -->
    <aside class="hidden md:flex md:w-64 md:flex-col bg-[#003153] text-[#F0E3CE] border-r-2 border-[#0D0D15] p-5 justify-between shrink-0">
      <div>
        <div class="flex items-center gap-3 pb-5 mb-6 border-b border-[#2A4056]">
          <div class="w-10 h-10 rounded-lg bg-[#E85D35] border-2 border-[#0D0D15] flex items-center justify-center text-[#F0E3CE]">
            <Landmark class="w-5 h-5" />
          </div>
          <div>
            <h1 class="font-bold text-base tracking-wide leading-tight">Budgeting</h1>
            <p class="text-[11px] font-mono text-[#F0E3CE]/75">Ukiyo-e Ledger</p>
          </div>
        </div>

        <nav class="space-y-2">
          <router-link
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            class="flex items-center gap-3 px-3.5 py-2.5 rounded-lg text-sm transition-colors duration-200 border"
            :class="
              route.path === item.to
                ? 'bg-[#E85D35] text-[#F0E3CE] border-[#0D0D15] font-medium shadow-[2px_2px_0px_#0D0D15]'
                : 'text-[#F0E3CE]/85 border-transparent hover:bg-[#2A4056] hover:text-[#F0E3CE]'
            "
          >
            <component :is="item.icon" class="w-4 h-4 shrink-0" />
            <span>{{ item.label }}</span>
          </router-link>
        </nav>
      </div>

      <div class="pt-4 border-t border-[#2A4056]">
        <div class="text-xs font-mono text-[#F0E3CE]/75 px-2">
          Mode Lokal (Offline-First)
        </div>
      </div>
    </aside>

    <!-- Main Content -->
    <div class="flex-1 flex flex-col pb-20 md:pb-0 min-w-0">
      <header class="bg-[#F7EFE1] border-b-2 border-[#0D0D15] px-4 md:px-6 py-3.5 sticky top-0 z-[100]">
        <div class="max-w-[1280px] mx-auto flex items-center justify-between gap-3">
          <div class="flex items-center gap-2.5 md:hidden">
            <div class="w-8 h-8 rounded-lg bg-[#E85D35] border border-[#0D0D15] text-[#F0E3CE] flex items-center justify-center">
              <Landmark class="w-4 h-4" />
            </div>
            <span class="font-bold text-[#0D0D15]">Budgeting</span>
          </div>

          <div class="hidden md:block text-xs font-mono text-[#2A4056]">
            {{ store.lastSyncMessage || 'Mode Offline-First Aktif • Sinkronisasi Google Sheets 2 Arah' }}
          </div>

          <button
            @click="store.syncNow()"
            class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-mono font-medium border-1.5 cursor-pointer transition hover:-translate-y-0.5"
            :class="syncBadge.cls"
          >
            <WifiOff v-if="syncBadge.offline" class="w-3.5 h-3.5" />
            <Wifi v-else class="w-3.5 h-3.5" />
            <span>{{ syncBadge.text }}</span>
          </button>
        </div>
      </header>

      <main class="flex-1 w-full max-w-[1280px] mx-auto px-6 py-6">
        <router-view v-slot="{ Component }">
          <Transition name="fade-page" mode="out-in">
            <component :is="Component" />
          </Transition>
        </router-view>
      </main>
    </div>

    <!-- Mobile Bottom Navigation -->
    <nav class="md:hidden fixed bottom-0 inset-x-0 bg-[#003153] border-t-2 border-[#0D0D15] flex justify-around py-2 z-[100]">
      <router-link
        v-for="item in navItems"
        :key="item.to"
        :to="item.to"
        class="flex flex-col items-center gap-0.5 px-2.5 py-1 rounded-lg text-[11px] font-medium transition"
        :class="route.path === item.to ? 'text-[#E85D35]' : 'text-[#F0E3CE]/80'"
      >
        <component :is="item.icon" class="w-5 h-5" />
        <span>{{ item.label }}</span>
      </router-link>
    </nav>
  </div>
</template>
