import { Network } from '@capacitor/network'
import { defineStore } from 'pinia'
import { localDb, seedDefaultCategoriesIfEmpty } from '../db/localDb'
import { isGoogleConnected, syncWithGoogleSheets } from '../services/googleSheetsService'
import {
  enqueueMutation,
  generateUUID,
  getPendingQueueCount,
  isDeviceOnline,
  syncWithServer,
} from '../services/syncService'

export const useBudgetingStore = defineStore('budgeting', {
  state: () => ({
    wallets: [],
    categories: [],
    budgets: [],
    transactions: [],
    isOnline: true,
    syncState: 'idle', // idle | syncing | synced | offline | error
    pendingCount: 0,
    lastSyncMessage: '',
    sheetsStatus: null,
  }),
  getters: {
    totalBalance: (state) =>
      state.wallets
        .filter((w) => w.is_active !== false)
        .reduce((acc, w) => acc + Number(w.current_balance || 0), 0),
    budgetProgressList: (state) =>
      state.budgets.map((b) => {
        const spent = state.transactions
          .filter((t) => {
            if (t.transaction_type !== 'expense') return false
            if (b.start_date && t.date < b.start_date) return false
            if (b.end_date && t.date > b.end_date) return false
            if (t.budget) return t.budget === b.id
            if (b.wallet && t.wallet !== b.wallet) return false
            return t.category === b.category
          })
          .reduce((acc, t) => acc + Number(t.amount || 0), 0)
        const limit = Number(b.amount_limit || 0)
        const pct = limit > 0 ? Math.min(100, Math.round((spent / limit) * 100)) : 0
        const cat = state.categories.find((c) => c.id === b.category)
        const wal = state.wallets.find((w) => w.id === b.wallet)
        return {
          ...b,
          category_name: cat?.name || b.category_name || '-',
          wallet_name: wal?.name || (b.wallet ? '-' : 'Semua Dompet'),
          spent_amount: spent,
          remaining_amount: limit - spent,
          usage_percentage: pct,
        }
      }),
  },
  actions: {
    async initNetworkWatcher() {
      this.isOnline = await isDeviceOnline()
      this.syncState = this.isOnline ? 'idle' : 'offline'

      const onOnline = async () => {
        this.isOnline = true
        await this.syncNow()
      }
      const onOffline = () => {
        this.isOnline = false
        this.syncState = 'offline'
      }

      window.addEventListener('online', onOnline)
      window.addEventListener('offline', onOffline)

      try {
        Network.addListener('networkStatusChange', async (status) => {
          this.isOnline = status.connected
          if (status.connected) {
            await this.syncNow()
          } else {
            this.syncState = 'offline'
          }
        })
      } catch {
        // Fallback to window listeners on web
      }
    },

    async loadFromLocal() {
      await seedDefaultCategoriesIfEmpty()
      const [wallets, categories, budgets, transactions, pending] = await Promise.all([
        localDb.wallets.toArray(),
        localDb.categories.toArray(),
        localDb.budgets.toArray(),
        localDb.transactions.toArray(),
        getPendingQueueCount(),
      ])
      this.wallets = wallets.filter((x) => !x.is_deleted)
      this.categories = categories.filter((x) => !x.is_deleted)
      this.budgets = budgets.filter((x) => !x.is_deleted)
      this.transactions = transactions
        .filter((x) => !x.is_deleted)
        .sort((a, b) => (b.date || '').localeCompare(a.date || ''))
      this.pendingCount = pending
    },

    async syncNow() {
      if (!(await isDeviceOnline())) {
        this.isOnline = false
        this.syncState = 'offline'
        this.pendingCount = await getPendingQueueCount()
        return
      }
      this.syncState = 'syncing'
      try {
        const res = await syncWithServer()
        await this.loadFromLocal()
        this.syncState = res.status === 'synced' ? 'synced' : 'idle'
        this.sheetsStatus = res.sheets_sync || null
        this.lastSyncMessage =
          res.sheets_sync?.status === 'synced'
            ? `Google Sheets: +${res.sheets_sync.pushed} push, +${res.sheets_sync.pulled} pull`
            : res.status === 'local'
            ? 'Mode Lokal (Offline-First)'
            : 'Tersinkronisasi'
      } catch (err) {
        this.syncState = 'error'
        this.lastSyncMessage = err.response?.data?.detail || err.message
      }
    },

    async saveWallet(payload, existingId = null) {
      const id = existingId || generateUUID()
      await enqueueMutation('wallet', id, 'upsert', {
        ...payload,
        current_balance: payload.initial_balance ?? 0,
      })
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async deleteWallet(id) {
      await enqueueMutation('wallet', id, 'delete')
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async saveCategory(payload, existingId = null) {
      const id = existingId || generateUUID()
      await enqueueMutation('category', id, 'upsert', payload)
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async deleteCategory(id) {
      await enqueueMutation('category', id, 'delete')
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async saveBudget(payload, existingId = null) {
      const id = existingId || generateUUID()
      await enqueueMutation('budget', id, 'upsert', payload)
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async deleteBudget(id) {
      await enqueueMutation('budget', id, 'delete')
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async saveTransaction(payload, existingId = null) {
      const id = existingId || generateUUID()
      await enqueueMutation('transaction', id, 'upsert', payload)
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async deleteTransaction(id) {
      await enqueueMutation('transaction', id, 'delete')
      await this.loadFromLocal()
      if (this.isOnline) await this.syncNow()
    },

    async triggerManualSheetsSync() {
      if (isGoogleConnected()) {
        const res = await syncWithGoogleSheets()
        await this.loadFromLocal()
        return res
      }
      throw new Error('Akun Google belum dihubungkan.')
    },
  },
})
