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
  { to: '/', label: 'Home', icon: LayoutDashboard },
  { to: '/wallets', label: 'Dompet', icon: Wallet },
  { to: '/transactions', label: 'Catat', icon: ArrowLeftRight },
  { to: '/budgets', label: 'Budget', icon: PieChart },
  { to: '/sheets', label: 'Sheets', icon: RefreshCw },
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
      text: 'Syncing...',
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
  <div class="min-h-[100dvh] flex flex-col pb-20 washi-bg">
    <header class="bg-[#F7EFE1] border-b-2 border-[#0D0D15] px-3 min-[360px]:px-4 md:px-6 py-3 sticky top-0 z-[100]">
      <div class="max-w-6xl mx-auto flex items-center justify-between gap-2">
        <div class="flex items-center gap-2 min-w-0">
          <div class="w-7 h-7 min-[360px]:w-8 min-[360px]:h-8 rounded-lg bg-[#E85D35] border border-[#0D0D15] text-[#F0E3CE] flex items-center justify-center shrink-0">
            <Landmark class="w-4 h-4" />
          </div>
          <div class="min-w-0">
            <span class="font-bold text-sm min-[360px]:text-base text-[#0D0D15] leading-none block truncate">
              Kasanara
            </span>
            <span class="hidden min-[360px]:block text-[10px] font-mono text-[#2A4056] truncate">
              Dunia Kas &amp; Anggaran
            </span>
          </div>
        </div>

        <button
          @click="store.syncNow()"
          class="inline-flex items-center gap-1.5 px-2.5 min-[360px]:px-3 py-1.5 rounded-lg text-[11px] min-[360px]:text-xs font-mono font-medium border-1.5 cursor-pointer transition active:translate-y-px shrink-0"
          :class="syncBadge.cls"
        >
          <WifiOff v-if="syncBadge.offline" class="w-3.5 h-3.5" />
          <Wifi v-else class="w-3.5 h-3.5" />
          <span>{{ syncBadge.text }}</span>
        </button>
      </div>
    </header>

    <main class="flex-1 w-full max-w-6xl mx-auto px-3 min-[360px]:px-4 md:px-6 py-4 md:py-6">
      <router-view v-slot="{ Component }">
        <Transition name="fade-page" mode="out-in">
          <component :is="Component" />
        </Transition>
      </router-view>
    </main>

    <nav class="fixed bottom-0 inset-x-0 bg-[#003153] border-t-2 border-[#0D0D15] py-2 px-2 z-[100]">
      <div class="max-w-6xl mx-auto flex justify-around items-center">
        <router-link
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="flex flex-col md:flex-row items-center gap-0.5 md:gap-2 px-2 md:px-3.5 py-1 md:py-1.5 rounded-lg text-[10px] min-[360px]:text-[11px] md:text-xs font-medium transition"
          :class="
            route.path === item.to
              ? 'text-[#E85D35] md:bg-[#E85D35] md:text-[#F0E3CE] md:border md:border-[#0D0D15]'
              : 'text-[#F0E3CE]/80 hover:text-[#F0E3CE]'
          "
        >
          <component :is="item.icon" class="w-4 h-4 min-[360px]:w-5 min-[360px]:h-5 md:w-4 md:h-4" />
          <span>{{ item.label }}</span>
        </router-link>
      </div>
    </nav>
  </div>
</template>
