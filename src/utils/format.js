export function formatCurrency(value, currency = 'IDR') {
  const num = Number(value || 0)
  return new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency,
    maximumFractionDigits: 0,
  }).format(num)
}

export function todayISO() {
  return new Date().toISOString().slice(0, 10)
}
