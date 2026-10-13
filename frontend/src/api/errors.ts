/** API çağrısı başarısız oldu. message kullanıcıya gösterilebilir. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message)
  }
}

/** Herhangi bir hatayı kullanıcıya gösterilecek metne çevirir. */
export function messageOf(error: unknown, fallback = 'Bir şeyler ters gitti. Tekrar dene.'): string {
  return error instanceof Error && error.message ? error.message : fallback
}
