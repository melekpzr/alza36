import { ApiError } from './errors'
import type {
  AcceptedField, AnswerResult, Api, Conversation, DailySet, Explanation, Field, FieldProposal, MyField,
  PlacementQuiz, TopicLevel, TopicSubscription,
} from './types'

// GEÇİCİ: Google ile giriş gelene kadar dev profilindeki demo kullanıcı.
const USER_ID = '00000000-0000-0000-0000-00000000aaaa'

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
    // Backend hataları ProblemDetail biçiminde döner; kullanıcıya gösterilecek metin "detail" alanında.
    const problem = await response.json().catch(() => ({}))
    throw new ApiError(response.status, problem.detail ?? `Sunucu ${response.status} hatası verdi.`)
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

const send = (method: 'POST' | 'PUT') => <T>(path: string, body?: unknown) =>
  request<T>(path, { method, body: body === undefined ? undefined : JSON.stringify(body) })
const post = send('POST')
const put = send('PUT')

export const httpApi: Api = {
  demo: false,
  myFields: () => request<MyField[]>('/my-fields'),
  updateFieldSettings: (fieldId, settings) => put<MyField>(`/my-fields/${fieldId}/settings`, settings),
  dailySet: (fieldId) => request<DailySet>(`/fields/${fieldId}/daily-set`),
  answer: (questionId, answer) => post<AnswerResult>('/answers', { questionId, answer }),
  flag: (questionId) => post<void>(`/questions/${questionId}/flag`),
  explanation: (questionId, depth) => request<Explanation>(`/questions/${questionId}/explanations/${depth}`),
  conversation: (questionId) => request<Conversation>(`/questions/${questionId}/conversation`),
  ask: (questionId, message) => post<Conversation>(`/questions/${questionId}/conversation`, { message }),
  fields: () => request<Field[]>('/fields'),
  subscriptions: () => request<TopicSubscription[]>('/subscriptions'),
  saveSubscriptions: (topicIds) => put<TopicSubscription[]>('/subscriptions', { topicIds }),
  placement: () => request<PlacementQuiz>('/placement'),
  submitPlacement: (answers) => post<TopicLevel[]>('/placement', { answers }),
  proposeField: (request) => post<FieldProposal>('/field-proposals', { request }),
  acceptProposal: (proposalId, topics) => post<AcceptedField>(`/field-proposals/${proposalId}/accept`, { topics }),
}
