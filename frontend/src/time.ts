/** Sunucu saati "07:30" ya da "07:30:00" döndürebilir; ekranda ve formda "07:30" kullanılır. */
export const hhmm = (time: string) => time.slice(0, 5)

/** Bugünün yerel tarihi, YYYY-MM-DD. */
export function localIsoDate(date = new Date()): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}
