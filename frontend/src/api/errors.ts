import { t } from '../i18n'

/** An API call failed. `message` can be shown to the user; `code` is the backend's ErrorMessage name, if any. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly code?: string,
  ) {
    super(message)
  }
}

const PLACEHOLDER = '{}'

/** The text for a backend error code, from the translation file; each `{}` is filled with the next argument. */
export function messageForCode(code: string | undefined, args: readonly string[] = []): string | undefined {
  const template = code ? t.errors.codes[code] : undefined
  if (!template) return undefined
  let next = 0
  return template.replaceAll(PLACEHOLDER, () => args[next++] ?? PLACEHOLDER)
}

/** Turns any error into text for the user. */
export function messageOf(error: unknown, fallback = t.errors.generic): string {
  return error instanceof Error && error.message ? error.message : fallback
}
