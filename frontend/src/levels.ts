import { t } from './i18n'

/** Level scale 1-5; the names come from the translation file. */
export const MAX_LEVEL = 5
const FALLBACK_LEVEL = 2

export const levelName = (level: number) => t.levels.names[level] ?? t.levels.names[FALLBACK_LEVEL]
