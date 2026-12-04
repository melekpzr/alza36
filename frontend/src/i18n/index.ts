import { tr, type Messages } from './tr'

/**
 * The texts of the active language. Only Turkish exists today; adding a language means writing another
 * `Messages` file and choosing it here (e.g. from the browser language).
 */
export const t: Messages = tr

export type { Messages }
