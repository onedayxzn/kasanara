import Dexie from 'dexie'

export const localDb = new Dexie('BudgetingOfflineDB')

localDb.version(1).stores({
  wallets: 'id, user_id, name, is_deleted, updated_at',
  categories: 'id, user_id, name, category_type, is_deleted, updated_at',
  budgets: 'id, user_id, category, wallet, is_deleted, updated_at',
  transactions: 'id, user_id, transaction_type, date, wallet, target_wallet, category, budget, is_deleted, updated_at',
  syncQueue: '++seq, entity, id, action, updated_at',
  syncMeta: 'key',
})

localDb.version(2).stores({
  wallets: 'id, user_id, name, is_deleted, updated_at',
  categories: 'id, user_id, name, category_type, is_deleted, updated_at',
  budgets: 'id, user_id, category, wallet, is_deleted, updated_at',
  transactions: 'id, user_id, transaction_type, date, wallet, target_wallet, category, budget, is_deleted, updated_at',
  bills: 'id, due_date, frequency, is_paid, is_deleted, updated_at',
  syncQueue: '++seq, entity, id, action, updated_at',
  syncMeta: 'key',
})

export function newUUID() {
  return crypto.randomUUID()
}

export async function seedDefaultCategoriesIfEmpty() {
  const count = await localDb.categories.count()
  if (count > 0) return
  const now = new Date().toISOString()
  const defaults = [
    { name: 'Makanan', category_type: 'expense', color: '#E85D35' },
    { name: 'Transportasi', category_type: 'expense', color: '#CC7722' },
    { name: 'Utilitas', category_type: 'expense', color: '#2A4056' },
    { name: 'Belanja', category_type: 'expense', color: '#7A5C3E' },
    { name: 'Gaji', category_type: 'income', color: '#003153' },
  ]
  await localDb.categories.bulkPut(
    defaults.map((d) => ({
      id: newUUID(),
      ...d,
      icon: 'tag',
      is_deleted: false,
      updated_at: now,
    }))
  )
}

export async function exportLocalBackup() {
  const [wallets, categories, budgets, transactions, bills] = await Promise.all([
    localDb.wallets.toArray(),
    localDb.categories.toArray(),
    localDb.budgets.toArray(),
    localDb.transactions.toArray(),
    localDb.bills.toArray(),
  ])
  return {
    exported_at: new Date().toISOString(),
    wallets: wallets.filter((x) => !x.is_deleted),
    categories: categories.filter((x) => !x.is_deleted),
    budgets: budgets.filter((x) => !x.is_deleted),
    transactions: transactions.filter((x) => !x.is_deleted),
    bills: bills.filter((x) => !x.is_deleted),
  }
}

export async function importLocalBackup(data) {
  if (!data || typeof data !== 'object') throw new Error('Format file backup tidak valid.')
  const validRows = (arr) =>
    Array.isArray(arr) ? arr.filter((x) => x && typeof x === 'object' && typeof x.id === 'string' && x.id) : []
  const w = validRows(data.wallets)
  const c = validRows(data.categories)
  const b = validRows(data.budgets)
  const t = validRows(data.transactions)
  const bl = validRows(data.bills)
  if (w.length) await localDb.wallets.bulkPut(w)
  if (c.length) await localDb.categories.bulkPut(c)
  if (b.length) await localDb.budgets.bulkPut(b)
  if (t.length) await localDb.transactions.bulkPut(t)
  if (bl.length) await localDb.bills.bulkPut(bl)
  await recalculateLocalWalletBalances()
}

export async function recalculateLocalWalletBalances() {
  const wallets = await localDb.wallets.toArray()
  const txs = (await localDb.transactions.toArray()).filter((t) => !t.is_deleted)

  for (const w of wallets) {
    const init = Number(w.initial_balance)
    let bal = Number.isFinite(init) ? init : 0
    for (const tx of txs) {
      const rawAmt = Number(tx.amount)
      const amt = Number.isFinite(rawAmt) ? rawAmt : 0
      if (tx.transaction_type === 'income' && tx.wallet === w.id) {
        bal += amt
      } else if (tx.transaction_type === 'expense' && tx.wallet === w.id) {
        bal -= amt
      } else if (tx.transaction_type === 'transfer') {
        if (tx.wallet === w.id) bal -= amt
        if (tx.target_wallet === w.id) bal += amt
      }
    }
    w.current_balance = bal.toFixed(2)
    await localDb.wallets.put(w)
  }
}
