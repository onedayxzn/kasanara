import { Network } from '@capacitor/network'
import { localDb, newUUID, recalculateLocalWalletBalances } from '../db/localDb'
import { isGoogleConnected, syncWithGoogleSheets } from './googleSheetsService'

export const generateUUID = newUUID

export async function isDeviceOnline() {
  try {
    const status = await Network.getStatus()
    return status.connected
  } catch {
    return navigator.onLine
  }
}

export async function enqueueMutation(entity, id, action, data = {}) {
  const now = new Date().toISOString()
  const tableMap = {
    wallet: localDb.wallets,
    category: localDb.categories,
    budget: localDb.budgets,
    transaction: localDb.transactions,
  }
  const table = tableMap[entity]

  if (table) {
    if (action === 'delete') {
      const existing = await table.get(id)
      if (existing) {
        await table.put({ ...existing, is_deleted: true, updated_at: now })
      }
    } else {
      const existing = await table.get(id)
      await table.put({
        ...(existing || {}),
        ...data,
        id,
        is_deleted: false,
        updated_at: now,
      })
    }
  }

  if (entity === 'wallet' || entity === 'transaction') {
    await recalculateLocalWalletBalances()
  }

  await localDb.syncQueue.add({ entity, id, action, updated_at: now, data })
}

export async function getPendingQueueCount() {
  return localDb.syncQueue.count()
}

export async function syncWithServer() {
  const online = await isDeviceOnline()
  if (!online) {
    return { status: 'offline', pending: await getPendingQueueCount() }
  }

  if (isGoogleConnected()) {
    const sheetsRes = await syncWithGoogleSheets()
    await localDb.syncQueue.clear()
    return { status: 'synced', sheets_sync: sheetsRes, pending: 0 }
  }
  return { status: 'local', pending: await getPendingQueueCount() }
}
