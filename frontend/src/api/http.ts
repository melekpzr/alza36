import { t } from '../i18n'
import { ApiError, messageForCode } from './errors'
import { session } from './session'
import type {
  AcceptedField, AnswerResult, Api, Conversation, CreditBalance, DailySet, Explanation, Field, FieldProposal, MyField,
  PlacementQuiz, Progress, Topic, TopicLevel, TopicSubscription,
} from './types'

const API_BASE = '/api'
const JSON_CONTENT_TYPE = 'application/json'
const BEARER = 'Bearer '
/**
 * Tunnels used to test on a phone (ngrok) answer browser requests with an HTML warning page unless this header is
 * present; other servers ignore it.
 */
const TUNNEL_WARNING_HEADER = 'ngrok-skip-browser-warning'
const TUNNEL_WARNING_SKIP = 'true'
const NO_CONTENT = 204
const UNAUTHORIZED = 401
/** Status used when the request never reached the server. */
const NETWORK_FAILURE = 0

/** A request to the backend. Adds the token if signed in; a 401 drops the session and shows the sign-in screen. */
export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = session.token()
  let response: Response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...init,
      headers: {
        'Content-Type': JSON_CONTENT_TYPE,
        [TUNNEL_WARNING_HEADER]: TUNNEL_WARNING_SKIP,
        ...(token ? { Authorization: `${BEARER}${token}` } : {}),
        ...init.headers,
      },
    })
  } catch {
    throw new ApiError(NETWORK_FAILURE, t.errors.network)
  }
  if (!response.ok) {
    // Backend errors are ProblemDetail: `code` names the message (translated here), `detail` is the server's text.
    const problem: { code?: string; args?: string[]; detail?: string } = await response.json().catch(() => ({}))
    if (response.status === UNAUTHORIZED && token && session.token() === token) {
      session.clear()
    }
    const message = messageForCode(problem.code, problem.args) ?? problem.detail ?? t.errors.status(response.status)
    throw new ApiError(response.status, message, problem.code)
  }
  if (response.status === NO_CONTENT) return undefined as T
  try {
    return await response.json()
  } catch {
    // Something other than the backend answered (e.g. a proxy's HTML page)
    throw new ApiError(response.status, t.errors.unexpectedResponse)
  }
}

const send = (method: 'POST' | 'PUT' | 'DELETE') => <T>(path: string, body?: unknown) =>
  request<T>(path, { method, body: body === undefined ? undefined : JSON.stringify(body) })
export const post = send('POST')
const put = send('PUT')
const del = send('DELETE')

export const httpApi: Api = {
  demo: false,
  myFields: () => request<MyField[]>('/my-fields'),
  progress: () => request<Progress>('/progress'),
  credits: () => request<CreditBalance>('/credits'),
  updateFieldSettings: (fieldId, settings) => put<MyField>(`/my-fields/${fieldId}/settings`, settings),
  dailySet: (fieldId) => request<DailySet>(`/fields/${fieldId}/daily-set`),
  answer: (questionId, answer) => post<AnswerResult>('/answers', { questionId, answer }),
  flag: (questionId) => post<void>(`/questions/${questionId}/flag`),
  explanation: (questionId, depth) => request<Explanation>(`/questions/${questionId}/explanations/${depth}`),
  conversation: (questionId) => request<Conversation>(`/questions/${questionId}/conversation`),
  ask: (questionId, message) => post<Conversation>(`/questions/${questionId}/conversation`, { message }),
  fields: () => request<Field[]>('/fields'),
  deleteField: (fieldId) => del<void>(`/fields/${fieldId}`),
  deleteTopic: (topicId) => del<void>(`/topics/${topicId}`),
  changeTopic: (topicId, name) => put<Topic>(`/topics/${topicId}`, { name }),
  subscriptions: () => request<TopicSubscription[]>('/subscriptions'),
  saveSubscriptions: (topicIds) => put<TopicSubscription[]>('/subscriptions', { topicIds }),
  placement: () => request<PlacementQuiz>('/placement'),
  submitPlacement: (answers) => post<TopicLevel[]>('/placement', { answers }),
  proposeField: (request) => post<FieldProposal>('/field-proposals', { request }),
  acceptProposal: (proposalId, topics) => post<AcceptedField>(`/field-proposals/${proposalId}/accept`, { topics }),
}
