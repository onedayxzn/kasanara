import { Capacitor } from '@capacitor/core'
import { LocalNotifications } from '@capacitor/local-notifications'
import { formatCurrency } from '../utils/format'

function isNative() {
  try {
    return Capacitor.isNativePlatform()
  } catch {
    return false
  }
}

export function billToNotificationId(billId) {
  let hash = 0
  const str = String(billId || '')
  for (let i = 0; i < str.length; i += 1) {
    hash = (hash * 31 + str.charCodeAt(i)) & 0x7fffffff
  }
  return hash || 1
}

export function computeReminderDate(dueDateStr, remindDaysBefore = 1) {
  if (!dueDateStr || !/^\d{4}-\d{2}-\d{2}$/.test(dueDateStr)) return null
  const [y, m, d] = dueDateStr.split('-').map(Number)
  const target = new Date(y, m - 1, d, 9, 0, 0, 0)
  target.setDate(target.getDate() - Number(remindDaysBefore || 0))
  return target
}

export async function requestNotificationPermission() {
  if (!isNative()) return true
  try {
    const perm = await LocalNotifications.checkPermissions()
    if (perm.display === 'granted') return true
    const req = await LocalNotifications.requestPermissions()
    return req.display === 'granted'
  } catch {
    return false
  }
}

export async function cancelBillReminder(billId) {
  if (!isNative() || !billId) return
  try {
    await LocalNotifications.cancel({
      notifications: [{ id: billToNotificationId(billId) }],
    })
  } catch {
    // Ignore if notification doesn't exist
  }
}

export async function scheduleBillReminder(bill) {
  if (!isNative() || !bill?.id) return
  await cancelBillReminder(bill.id)
  if (bill.is_paid || bill.is_deleted) return

  const notifyAt = computeReminderDate(bill.due_date, bill.remind_days_before ?? 1)
  if (!notifyAt || notifyAt.getTime() <= Date.now()) return

  const granted = await requestNotificationPermission()
  if (!granted) return

  const daysBefore = Number(bill.remind_days_before ?? 1)
  const whenText =
    daysBefore === 0
      ? 'Jatuh tempo hari ini'
      : `Jatuh tempo ${daysBefore} hari lagi (${bill.due_date})`

  try {
    await LocalNotifications.schedule({
      notifications: [
        {
          id: billToNotificationId(bill.id),
          title: `Tagihan: ${bill.title}`,
          body: `${whenText} — ${formatCurrency(bill.amount)}`,
          schedule: { at: notifyAt },
          extra: { billId: bill.id },
        },
      ],
    })
  } catch {
    // Non-fatal on devices restricting background alarms
  }
}

export async function resyncAllBillReminders(bills = []) {
  if (!isNative()) return
  for (const bill of bills) {
    await scheduleBillReminder(bill)
  }
}
