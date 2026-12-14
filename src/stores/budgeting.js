import { Network } from '@capacitor/network'
import { defineStore } from 'pinia'
import { localDb, seedDefaultCategoriesIfEmpty } from '../db/localDb'
import { cancelBillReminder, scheduleBillReminder } from '../services/billNotificationService'
import { isGoogleConnected, syncWithGoogleSheets } from '../services/googleSheetsService'
import { todayISO } from '../utils/format'
import {
  enqueueMutation,
  generateUUID,
  getPendingQueueCount,
  isDeviceOnline,
  syncWithServer,
} from '../services/syncService'

function advanceDueDate(dueDateStr, frequency) {
  if (!dueDateStr || !/^\d{4}-\d{2}-\d{2}$/.test(dueDateStr)) return todayISO()
  const [y, m, d] = dueDateStr.split('-').map(Number)
  if (frequency === 'weekly') {
    const dt = new Date(y, m - 1, d + 7)
    return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`
  }
  if (frequency === 'monthly') {
    const nextMonth = new Date(y, m, 1)
    const lastDay = new Date(nextMonth.getFullYear(), nextMonth.getMonth() + 1, 0).getDate()
    const day = Math.min(d, lastDay)
    return `${nextMonth.getFullYear()}-${String(nextMonth.getMonth() + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`
  }
  if (frequency === 'yearly') {
    const nextYear = new Date(y + 1, m - 1, 1)
    const lastDay = new Date(nextYear.getFullYear(), nextYear.getMonth() + 1, 0).getDate()
    const day = Math.min(d, lastDay)
    return `${nextYear.getFullYear()}-${String(nextYear.getMonth() + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`
  }
  return dueDateStr
}

function diffDaysFromToday(dueDateStr) {
  if (!dueDateStr || !/^\d{4}-\d{2}-\d{2}$/.test(dueDateStr)) return 999
  const todayStr = todayISO()
  const [ty, tm, td] = todayStr.split('-').map(Number)
  const [dy, dm, dd] = dueDateStr.split('-').map(Number)
  const tUtc = Date.UTC(ty, tm - 1, td)
  const dUtc = Date.UTC(dy, dm - 1, dd)
  return Math.round((dUtc - tUtc) / 86400000)
}

export const useBudgetingStore = defineStore('budgeting', {
  state: () => ({
    wallets: [],
    categories: [],
    budgets: [],
    transactions: [],
    bills: [],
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
    upcomingBills: (state) =>
      state.bills
        .filter((b) => !b.is_paid)
        .map((b) => {
          const daysLeft = diffDaysFromToday(b.due_date)
          let urgency = 'upcoming'
          if (daysLeft < 0) urgency = 'overdue'
          else if (daysLeft === 0) urgency = 'due_today'
          else if (daysLeft <= 3) urgency = 'due_soon'
          const cat = state.categories.find((c) => c.id === b.category)
          const wal = state.wallets.find((w) => w.id === b.wallet)
          return {
            ...b,
            days_left: daysLeft,
            urgency,
            category_name: cat?.name || '-',
            wallet_name: wal?.name || '-',
          }
        })
        .sort((a, b) => (a.due_date || '').localeCompare(b.due_date || '')),
    dueBillsCount() {
      return this.upcomingBills.filter((b) => b.days_left <= 3).length
    },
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
      const [wallets, categories, budgets, transactions, bills, pending] = await Promise.all([
        localDb.wallets.toArray(),
        localDb.categories.toArray(),
        localDb.budgets.toArray(),
        localDb.transactions.toArray(),
        localDb.bills.toArray(),
        getPendingQueueCount(),
      ])
      this.wallets = wallets.filter((x) => !x.is_deleted)
      this.categories = categories.filter((x) => !x.is_deleted)
      this.budgets = budgets.filter((x) => !x.is_deleted)
      this.transactions = transactions
        .filter((x) => !x.is_deleted)
        .sort((a, b) => (b.date || '').localeCompare(a.date || ''))
      this.bills = bills
        .filter((x) => !x.is_deleted)
        .sort((a, b) => (a.due_date || '').localeCompare(b.due_date || ''))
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

    async saveBill(payload, existingId = null) {
      const id = existingId || generateUUID()
      const prev = existingId ? await localDb.bills.get(existingId) : null
      const record = {
        ...(prev || {}),
        ...payload,
        id,
        amount: Number(payload.amount || 0),
        remind_days_before: Number(payload.remind_days_before ?? 1),
        is_paid: Boolean(payload.is_paid ?? false),
        is_deleted: false,
        updated_at: new Date().toISOString(),
      }
      await localDb.bills.put(record)
      await scheduleBillReminder(record)
      await this.loadFromLocal()
      return record
    },

    async deleteBill(id) {
      const prev = await localDb.bills.get(id)
      if (prev) {
        await localDb.bills.put({
          ...prev,
          is_deleted: true,
          updated_at: new Date().toISOString(),
        })
      }
      await cancelBillReminder(id)
      await this.loadFromLocal()
    },

    async payBill(bill, { walletId, paidDate } = {}) {
      const targetWallet = walletId || bill.wallet
      if (!targetWallet) {
        throw new Error('Pilih dompet pembayaran terlebih dahulu.')
      }
      await this.saveTransaction({
        transaction_type: 'expense',
        amount: Number(bill.amount || 0),
        date: paidDate || todayISO(),
        description: `Tagihan: ${bill.title}`,
        wallet: targetWallet,
        category: bill.category || '',
      })

      const now = new Date().toISOString()
      const isRecurring = bill.frequency && bill.frequency !== 'once'
      const updatedBill = {
        ...bill,
        wallet: targetWallet,
        last_paid_at: now,
        is_paid: !isRecurring,
        due_date: isRecurring ? advanceDueDate(bill.due_date, bill.frequency) : bill.due_date,
        updated_at: now,
      }
      await localDb.bills.put(updatedBill)
      await scheduleBillReminder(updatedBill)
      await this.loadFromLocal()
      return updatedBill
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
