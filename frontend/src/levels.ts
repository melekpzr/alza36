/** 1-5 arası seviyenin kullanıcıya gösterilen adı. */
export const LEVEL_NAMES: Record<number, string> = {
  1: 'Yeni başlıyor',
  2: 'Temel',
  3: 'Orta',
  4: 'İyi',
  5: 'İleri',
}

export const MAX_LEVEL = 5

export const levelName = (level: number) => LEVEL_NAMES[level] ?? LEVEL_NAMES[2]
