import type { AnswerResult, Api, DailySet } from './types'

// GEÇİCİ: Google ile giriş gelene kadar dev profilindeki demo kullanıcı.
const USER_ID = '00000000-0000-0000-0000-00000000aaaa'

export class ApiError extends Error {
  constructor(readonly status: number, message: string) {
    super(message)
  }
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api${path}`, {
      ...init,
      headers: { 'Content-Type': 'application/json', 'X-User-Id': USER_ID, ...init.headers },
    })
  } catch {
    throw new ApiError(0, 'Sunucuya ulaşılamadı. İnternet bağlantını kontrol edip tekrar dene.')
  }
  if (!response.ok) {
    const body = await response.json().catch(() => ({}))
    throw new ApiError(response.status, body.error ?? `Sunucu ${response.status} hatası verdi.`)
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

export const httpApi: Api = {
  demo: false,
  dailySet: () => request<DailySet>('/daily-set'),
  answer: (questionId, answer) =>
    request<AnswerResult>('/answers', { method: 'POST', body: JSON.stringify({ questionId, answer }) }),
  flag: (questionId) => request<void>(`/questions/${questionId}/flag`, { method: 'POST' }),
}
