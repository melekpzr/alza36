import type { MyField } from './api'

/** Questions still open today in a field; a set not opened yet counts with its planned size. */
export function remainingToday(field: MyField): number {
  return field.today ? field.today.total - field.today.answered : field.settings.dailySize
}

/** The field to continue with: a started set first, otherwise the first field with questions left. */
export function nextField(fields: MyField[], except?: string): MyField | undefined {
  const open = fields.filter((f) => f.fieldId !== except && remainingToday(f) > 0)
  return open.find((f) => f.today && f.today.answered > 0) ?? open[0]
}
