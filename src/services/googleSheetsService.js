import { App as CapApp } from '@capacitor/app'
import { Browser } from '@capacitor/browser'
import { Capacitor } from '@capacitor/core'
import { localDb, recalculateLocalWalletBalances } from '../db/localDb'

const DRIVE_API = 'https://www.googleapis.com/drive/v3/files'
const SHEETS_API = 'https://sheets.googleapis.com/v4/spreadsheets'
const OAUTH_SCOPE = 'https://www.googleapis.com/auth/drive.file'
const ANDROID_REDIRECT_URI = 'com.budgeting.keuangan:/oauth2redirect'

const SHEET_SCHEMAS = {
  Wallets: ['id', 'name', 'wallet_type', 'currency', 'initial_balance', 'current_balance', 'is_deleted', 'updated_at'],
  Categories: ['id', 'name', 'category_type', 'color', 'is_deleted', 'updated_at'],
  Budgets: ['id', 'name', 'category', 'wallet', 'amount_limit', 'period', 'start_date', 'end_date', 'is_deleted', 'updated_at'],
  Transactions: ['id', 'transaction_type', 'amount', 'date', 'description', 'wallet', 'target_wallet', 'category', 'budget', 'is_deleted', 'updated_at'],
}

export function getGoogleSheetsConfig() {
  return {
    clientId: localStorage.getItem('google_client_id') || import.meta.env.VITE_GOOGLE_CLIENT_ID || '',
    accessToken: localStorage.getItem('google_access_token') || '',
    refreshToken: localStorage.getItem('google_refresh_token') || '',
    expiresAt: Number(localStorage.getItem('google_token_expires_at') || 0),
    spreadsheetId: localStorage.getItem('google_spreadsheet_id') || '',
    autoSync: localStorage.getItem('google_auto_sync') !== 'false',
  }
}

export function saveGoogleSheetsConfig({ clientId, spreadsheetId, autoSync }) {
  if (clientId !== undefined) localStorage.setItem('google_client_id', clientId.trim())
  if (spreadsheetId !== undefined) localStorage.setItem('google_spreadsheet_id', spreadsheetId.trim())
  if (autoSync !== undefined) localStorage.setItem('google_auto_sync', String(Boolean(autoSync)))
}

export function isGoogleConnected() {
  const cfg = getGoogleSheetsConfig()
  return Boolean(cfg.accessToken || cfg.refreshToken)
}

export function disconnectGoogle() {
  localStorage.removeItem('google_access_token')
  localStorage.removeItem('google_refresh_token')
  localStorage.removeItem('google_token_expires_at')
}

function saveTokenResponse(data) {
  if (data.access_token) localStorage.setItem('google_access_token', data.access_token)
  if (data.refresh_token) localStorage.setItem('google_refresh_token', data.refresh_token)
  if (data.expires_in) {
    localStorage.setItem('google_token_expires_at', String(Date.now() + Number(data.expires_in) * 1000 - 30000))
  }
}

function base64UrlEncode(buffer) {
  return btoa(String.fromCharCode(...new Uint8Array(buffer)))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '')
}

async function createPkcePair() {
  const bytes = crypto.getRandomValues(new Uint8Array(32))
  const verifier = base64UrlEncode(bytes)
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier))
  return { verifier, challenge: base64UrlEncode(digest) }
}

function loadGisScript() {
  if (window.google?.accounts?.oauth2) return Promise.resolve()
  return new Promise((resolve, reject) => {
    const s = document.createElement('script')
    s.src = 'https://accounts.google.com/gsi/client'
    s.async = true
    s.onload = resolve
    s.onerror = () => reject(new Error('Gagal memuat Google Identity Services.'))
    document.head.appendChild(s)
  })
}

export async function connectGoogleAccount(clientIdOverride) {
  if (clientIdOverride) saveGoogleSheetsConfig({ clientId: clientIdOverride })
  const { clientId } = getGoogleSheetsConfig()
  if (!clientId) {
    throw new Error('Masukkan Google OAuth Client ID terlebih dahulu.')
  }

  if (Capacitor.isNativePlatform()) {
    const { verifier, challenge } = await createPkcePair()
    const authUrl = new URL('https://accounts.google.com/o/oauth2/v2/auth')
    authUrl.searchParams.set('client_id', clientId)
    authUrl.searchParams.set('redirect_uri', ANDROID_REDIRECT_URI)
    authUrl.searchParams.set('response_type', 'code')
    authUrl.searchParams.set('scope', OAUTH_SCOPE)
    authUrl.searchParams.set('code_challenge', challenge)
    authUrl.searchParams.set('code_challenge_method', 'S256')
    authUrl.searchParams.set('access_type', 'offline')
    authUrl.searchParams.set('prompt', 'consent')

    return new Promise((resolve, reject) => {
      let listenerHandle = null
      const cleanup = () => listenerHandle?.remove()

      CapApp.addListener('appUrlOpen', async ({ url }) => {
        if (!url.startsWith('com.budgeting.keuangan:')) return
        cleanup()
        try {
          await Browser.close()
        } catch {
          // Ignore if already closed
        }
        const parsed = new URL(url)
        const err = parsed.searchParams.get('error')
        const code = parsed.searchParams.get('code')
        if (err || !code) {
          reject(new Error(err || 'Otorisasi Google dibatalkan.'))
          return
        }
        try {
          const tokenResp = await fetch('https://oauth2.googleapis.com/token', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: new URLSearchParams({
              client_id: clientId,
              code,
              code_verifier: verifier,
              grant_type: 'authorization_code',
              redirect_uri: ANDROID_REDIRECT_URI,
            }),
          })
          const tokenData = await tokenResp.json()
          if (!tokenResp.ok) throw new Error(tokenData.error_description || 'Gagal menukar token Google.')
          saveTokenResponse(tokenData)
          resolve(tokenData.access_token)
        } catch (e) {
          reject(e)
        }
      }).then((h) => {
        listenerHandle = h
      })

      Browser.open({ url: authUrl.toString() })
    })
  }

  // Web GIS Token Client
  await loadGisScript()
  return new Promise((resolve, reject) => {
    const client = window.google.accounts.oauth2.initTokenClient({
      client_id: clientId,
      scope: OAUTH_SCOPE,
      callback: (resp) => {
        if (resp.error) {
          reject(new Error(resp.error_description || resp.error))
          return
        }
        saveTokenResponse(resp)
        resolve(resp.access_token)
      },
    })
    client.requestAccessToken({ prompt: 'consent' })
  })
}

async function getValidAccessToken() {
  const cfg = getGoogleSheetsConfig()
  if (cfg.accessToken && Date.now() < cfg.expiresAt) return cfg.accessToken

  if (cfg.refreshToken && cfg.clientId) {
    const resp = await fetch('https://oauth2.googleapis.com/token', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({
        client_id: cfg.clientId,
        refresh_token: cfg.refreshToken,
        grant_type: 'refresh_token',
      }),
    })
    const data = await resp.json()
    if (resp.ok && data.access_token) {
      saveTokenResponse(data)
      return data.access_token
    }
  }

  if (cfg.accessToken && !cfg.expiresAt) return cfg.accessToken
  throw new Error('Sesi Google berakhir. Ketuk "Hubungkan Akun Google" lagi.')
}

async function googleFetch(url, token, options = {}) {
  const resp = await fetch(url, {
    ...options,
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
  })
  const json = await resp.json().catch(() => ({}))
  if (!resp.ok) {
    throw new Error(json.error?.message || `Google API error (${resp.status})`)
  }
  return json
}

export async function ensureSpreadsheet() {
  const token = await getValidAccessToken()
  let { spreadsheetId } = getGoogleSheetsConfig()

  if (spreadsheetId) {
    try {
      await googleFetch(`${SHEETS_API}/${spreadsheetId}?fields=spreadsheetId`, token)
      return { spreadsheetId, token }
    } catch {
      spreadsheetId = ''
    }
  }

  // Search existing file in Drive
  const q = encodeURIComponent(
    "name='Budgeting Keuangan - Data' and mimeType='application/vnd.google-apps.spreadsheet' and trashed=false"
  )
  const list = await googleFetch(`${DRIVE_API}?q=${q}&fields=files(id,name)`, token)
  if (list.files?.length > 0) {
    spreadsheetId = list.files[0].id
    saveGoogleSheetsConfig({ spreadsheetId })
    return { spreadsheetId, token }
  }

  // Auto-create 1 Spreadsheet with 4 tabs
  const created = await googleFetch(SHEETS_API, token, {
    method: 'POST',
    body: JSON.stringify({
      properties: { title: 'Budgeting Keuangan - Data' },
      sheets: Object.keys(SHEET_SCHEMAS).map((title) => ({ properties: { title } })),
    }),
  })
  spreadsheetId = created.spreadsheetId
  saveGoogleSheetsConfig({ spreadsheetId })

  // Write header rows
  await googleFetch(`${SHEETS_API}/${spreadsheetId}/values:batchUpdate`, token, {
    method: 'POST',
    body: JSON.stringify({
      valueInputOption: 'RAW',
      data: Object.entries(SHEET_SCHEMAS).map(([sheet, cols]) => ({
        range: `${sheet}!A1`,
        values: [cols],
      })),
    }),
  })

  return { spreadsheetId, token }
}

function rowToRecord(cols, row) {
  const obj = {}
  cols.forEach((col, i) => {
    const val = row[i] ?? ''
    if (col === 'is_deleted') {
      obj[col] = val === true || val === 'true' || val === 'TRUE'
    } else if (['amount', 'initial_balance', 'current_balance', 'amount_limit'].includes(col)) {
      obj[col] = Number(val || 0)
    } else {
      obj[col] = val === '' ? null : val
    }
  })
  if (obj.description === null) obj.description = ''
  return obj
}

function recordToRow(cols, rec) {
  return cols.map((col) => {
    const v = rec[col]
    if (v === null || v === undefined) return ''
    if (typeof v === 'boolean') return v ? 'true' : 'false'
    return String(v)
  })
}

export async function syncWithGoogleSheets() {
  const { spreadsheetId, token } = await ensureSpreadsheet()

  const ranges = Object.keys(SHEET_SCHEMAS)
    .map((s) => `ranges=${encodeURIComponent(`${s}!A1:Z`)}`)
    .join('&')
  const batch = await googleFetch(`${SHEETS_API}/${spreadsheetId}/values:batchGet?${ranges}`, token)

  const tables = {
    Wallets: localDb.wallets,
    Categories: localDb.categories,
    Budgets: localDb.budgets,
    Transactions: localDb.transactions,
  }

  let pushed = 0
  let pulled = 0
  const writeData = []

  const sheetNames = Object.keys(SHEET_SCHEMAS)
  for (let idx = 0; idx < sheetNames.length; idx++) {
    const sheetName = sheetNames[idx]
    const cols = SHEET_SCHEMAS[sheetName]
    const table = tables[sheetName]
    const remoteValues = batch.valueRanges?.[idx]?.values || []
    const remoteRows = remoteValues.slice(1).filter((r) => r[0])

    const localItems = await table.toArray()
    const mergedMap = new Map()

    for (const item of localItems) {
      mergedMap.set(item.id, item)
    }

    for (const row of remoteRows) {
      const remoteObj = rowToRecord(cols, row)
      const localObj = mergedMap.get(remoteObj.id)
      if (!localObj) {
        mergedMap.set(remoteObj.id, remoteObj)
        await table.put(remoteObj)
        pulled++
      } else {
        const localTs = new Date(localObj.updated_at || 0).getTime()
        const remoteTs = new Date(remoteObj.updated_at || 0).getTime()
        if (remoteTs > localTs) {
          mergedMap.set(remoteObj.id, remoteObj)
          await table.put(remoteObj)
          pulled++
        } else if (localTs > remoteTs) {
          pushed++
        }
      }
    }

    // Count newly added local rows not yet in remote
    const remoteIds = new Set(remoteRows.map((r) => r[0]))
    for (const item of localItems) {
      if (!remoteIds.has(item.id)) pushed++
    }

    const allRows = [cols, ...Array.from(mergedMap.values()).map((rec) => recordToRow(cols, rec))]
    writeData.push({ range: `${sheetName}!A1`, values: allRows })
  }

  // Clear and write merged sheets
  await Promise.all(
    sheetNames.map((s) =>
      googleFetch(`${SHEETS_API}/${spreadsheetId}/values/${encodeURIComponent(`${s}!A1:Z`)}:clear`, token, {
        method: 'POST',
        body: '{}',
      })
    )
  )
  await googleFetch(`${SHEETS_API}/${spreadsheetId}/values:batchUpdate`, token, {
    method: 'POST',
    body: JSON.stringify({ valueInputOption: 'RAW', data: writeData }),
  })

  await recalculateLocalWalletBalances()
  return {
    status: 'synced',
    pushed,
    pulled,
    spreadsheetId,
    spreadsheetUrl: `https://docs.google.com/spreadsheets/d/${spreadsheetId}`,
  }
}
