// Tarih metinleri. Tarihler backend'den "YYYY-MM-DD" olarak gelir ve yerel gün olarak yorumlanır.

function parseLocal(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d)
}

/** "13 Ekim Salı" */
export function formatDayHeading(iso: string): string {
  return new Intl.DateTimeFormat('tr-TR', { day: 'numeric', month: 'long', weekday: 'long' }).format(parseLocal(iso))
}

/** Bir sonraki tekrarın bugüne göre ifadesi: "yarın", "6 gün sonra", "3 hafta sonra". */
export function formatNextReview(nextIso: string, todayIso: string): string {
  const days = Math.round((parseLocal(nextIso).getTime() - parseLocal(todayIso).getTime()) / 86_400_000)
  if (days <= 0) return 'bugün'
  if (days === 1) return 'yarın'
  if (days < 14) return `${days} gün sonra`
  if (days < 60) return `${Math.round(days / 7)} hafta sonra`
  return `${Math.round(days / 30)} ay sonra`
}
