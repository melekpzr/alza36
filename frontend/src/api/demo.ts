import {
  DEMO_FIELDS, DEMO_INITIAL_TOPICS, DEMO_KUBERNETES, DEMO_PLACEMENT_QUESTIONS, DEMO_QUESTIONS_FIELD,
} from './demoCatalog'
import { DEMO_QUESTIONS, type DemoQuestion } from './demoQuestions'
import { ApiError } from './errors'
import { DEFAULT_LEVEL, placementLevel, type Evidence } from './placementLevel'
import type {
  AnswerResult, Api, ChatTurn, Conversation, DailySet, Field, FieldProposal, FieldSettings, MyField,
  TopicSubscription,
} from './types'

// Demo modu: backend olmadan, tarayıcı içinde çalışır. Veriler sayfa açık kaldığı sürece tutulur.
// Basitleştirmeler: aralıklı tekrarın yalnızca ilk adımı gösterilir (her cevaptan sonra tekrar yarın);
// günlük örnek sorular yalnızca Mikroservis alanında var; AI yerine hazır metinler kullanılır.

const DAILY_FOLLOW_UPS = 15
const DEFAULT_SETTINGS: FieldSettings = { notifyAt: '08:00', notificationsEnabled: true, dailySize: 5 }
const DEMO_REPLY =
  'Bu deneme sürümünde takip soruları cevaplanmıyor. Gerçek uygulamada AI, sorunu bu sorunun bağlamıyla birlikte cevaplar.'
const DEMO_AI_ONLY_KUBERNETES =
  'Deneme sürümünde yapay zekâ yok; yalnızca "Kubernetes" örneği çalışır. Gerçek uygulamada her istek değerlendirilir.'

// ---------- durum ----------
const fields: Field[] = structuredClone(DEMO_FIELDS)
const answers = new Map<string, AnswerResult>()
const threads = new Map<string, ChatTurn[]>()
const settings = new Map<string, FieldSettings>()
const proposals = new Map<string, FieldProposal>()
let followUpsUsed = 0
let subscriptions: TopicSubscription[] = DEMO_INITIAL_TOPICS.map((topicId) => ({ topicId, level: 3, placed: true }))

// ---------- yardımcılar ----------
const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms))
const sameText = (a: string, b: string) => a.trim().toLocaleLowerCase('tr') === b.trim().toLocaleLowerCase('tr')

function isoDate(daysFromToday: number): string {
  const d = new Date()
  d.setDate(d.getDate() + daysFromToday)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const allTopics = () => fields.flatMap((f) => f.topics.map((t) => ({ ...t, fieldId: f.id })))
const topicName = (id: string) => allTopics().find((t) => t.id === id)?.name ?? ''
const fieldOf = (topicId: string) => allTopics().find((t) => t.id === topicId)?.fieldId
const unplacedTopics = () => subscriptions.filter((s) => !s.placed).map((s) => s.topicId)
const subscribedFieldIds = () => [...new Set(subscriptions.map((s) => fieldOf(s.topicId)).filter(Boolean))] as string[]

function field(id: string): Field {
  const f = fields.find((x) => x.id === id)
  if (!f) throw new ApiError(404, 'Alan bulunamadı.')
  return f
}

function question(id: string): DemoQuestion {
  const q = DEMO_QUESTIONS.find((x) => x.id === id)
  if (!q) throw new ApiError(404, 'Soru bulunamadı.')
  return q
}

function requireAnswered(id: string) {
  if (!answers.has(id)) throw new ApiError(409, 'Anlatım için önce soruyu cevapla.')
}

const questionsOf = (fieldId: string) => (fieldId === DEMO_QUESTIONS_FIELD ? DEMO_QUESTIONS : [])

function myField(fieldId: string): MyField {
  const f = field(fieldId)
  const questions = questionsOf(fieldId)
  return {
    fieldId,
    name: f.name,
    description: f.description,
    topicCount: subscriptions.filter((s) => fieldOf(s.topicId) === fieldId).length,
    settings: settings.get(fieldId) ?? DEFAULT_SETTINGS,
    today: questions.length > 0
      ? { total: questions.length, answered: questions.filter((q) => answers.has(q.id)).length }
      : null,
  }
}

function addSubscriptions(topicIds: string[], placed: boolean) {
  const fresh = topicIds
    .filter((id) => !subscriptions.some((s) => s.topicId === id))
    .map((topicId) => ({ topicId, level: DEFAULT_LEVEL, placed }))
  subscriptions = [...subscriptions, ...fresh]
}

function conversationOf(id: string): Conversation {
  return { turns: threads.get(id) ?? [], remainingToday: DAILY_FOLLOW_UPS - followUpsUsed }
}

// ---------- API ----------
export const demoApi: Api = {
  demo: true,

  async myFields() {
    await wait(200)
    return subscribedFieldIds()
      .map(myField)
      .sort((a, b) => a.name.localeCompare(b.name, 'tr'))
  },

  async updateFieldSettings(fieldId, next) {
    await wait(200)
    settings.set(fieldId, { ...next, notifyAt: next.notifyAt.slice(0, 5) })
    return myField(fieldId)
  },

  async dailySet(fieldId): Promise<DailySet> {
    await wait(250)
    const questions = questionsOf(fieldId)
    return {
      id: `demo-${fieldId}`,
      fieldId,
      fieldName: field(fieldId).name,
      date: isoDate(0),
      completed: questions.length > 0 && questions.every((q) => answers.has(q.id)),
      questions: questions.map(({ id, type, difficulty, prompt, options }) => ({
        id, type, difficulty, prompt, options, answered: answers.get(id) ?? null,
      })),
    }
  },

  async answer(questionId, givenAnswer) {
    await wait(200)
    const previous = answers.get(questionId)
    if (previous) return previous
    const q = question(questionId)
    const result: AnswerResult = {
      correct: sameText(givenAnswer, q.correctAnswer),
      givenAnswer,
      correctAnswer: q.correctAnswer,
      explanation: q.explanation,
      nextReview: isoDate(1),
    }
    answers.set(questionId, result)
    return result
  },

  async flag(questionId) {
    question(questionId)
    await wait(150)
  },

  async explanation(questionId, depth) {
    requireAnswered(questionId)
    await wait(700)
    const { tutor } = question(questionId)
    return { depth, text: depth === 'SIMPLE' ? tutor.simple : tutor.deeper }
  },

  async conversation(questionId) {
    await wait(150)
    return conversationOf(questionId)
  },

  async ask(questionId, message) {
    requireAnswered(questionId)
    if (followUpsUsed >= DAILY_FOLLOW_UPS) {
      throw new ApiError(429, 'Bugünkü takip sorusu hakkın doldu. Yarın yeniden sorabilirsin.')
    }
    await wait(600)
    followUpsUsed++
    const thread = threads.get(questionId) ?? []
    threads.set(questionId, [...thread, { role: 'USER', text: message }, { role: 'TUTOR', text: DEMO_REPLY }])
    return conversationOf(questionId)
  },

  async fields() {
    await wait(150)
    return fields
  },

  async subscriptions() {
    await wait(100)
    return subscriptions
  },

  async saveSubscriptions(topicIds) {
    await wait(250)
    subscriptions = topicIds.map(
      (topicId) => subscriptions.find((s) => s.topicId === topicId) ?? { topicId, level: DEFAULT_LEVEL, placed: false },
    )
    return subscriptions
  },

  async placement() {
    await wait(250)
    const pending = unplacedTopics()
    return {
      questions: DEMO_PLACEMENT_QUESTIONS.filter((q) => pending.includes(q.topicId)).map(
        ({ id, topicId, prompt, options }) => ({
          id, topicId, topicName: topicName(topicId), prompt, options,
          type: options.length === 2 ? 'TRUE_FALSE' as const : 'MULTIPLE_CHOICE' as const,
        }),
      ),
    }
  },

  async submitPlacement(submitted) {
    await wait(400)
    const evidence = new Map<string, Evidence[]>()
    for (const { questionId, answer } of submitted) {
      const q = DEMO_PLACEMENT_QUESTIONS.find((x) => x.id === questionId)
      if (!q) continue
      evidence.set(q.topicId, [
        ...(evidence.get(q.topicId) ?? []),
        { difficulty: q.difficulty, correct: sameText(answer, q.correctAnswer) },
      ])
    }
    const results = unplacedTopics().map((topicId) => {
      const topicEvidence = evidence.get(topicId) ?? []
      return { topicId, topicName: topicName(topicId), level: placementLevel(topicEvidence), assessed: topicEvidence.length > 0 }
    })
    subscriptions = subscriptions.map((s) => {
      const placed = results.find((r) => r.topicId === s.topicId)
      return placed ? { ...s, level: placed.level, placed: true } : s
    })
    return results.sort((a, b) => a.topicName.localeCompare(b.topicName, 'tr'))
  },

  async proposeField(request) {
    await wait(1200)
    const id = `proposal-${proposals.size + 1}`
    const existing = fields.find((f) => sameText(f.name, request) || sameText(f.slug, request))
    let proposal: FieldProposal
    if (existing) {
      proposal = {
        id, status: 'EXISTING', name: existing.name, description: existing.description, topics: [],
        existingFieldId: existing.id, reason: null,
      }
    } else if (/kubernetes|k8s/i.test(request)) {
      proposal = { id, status: 'NEW', ...DEMO_KUBERNETES, existingFieldId: null, reason: null }
    } else {
      throw new ApiError(503, DEMO_AI_ONLY_KUBERNETES)
    }
    proposals.set(id, proposal)
    return proposal
  },

  async acceptProposal(proposalId, selected) {
    await wait(500)
    const proposal = proposals.get(proposalId)
    if (!proposal) throw new ApiError(404, 'Öneri bulunamadı.')
    proposals.delete(proposalId)

    if (proposal.status === 'EXISTING' && proposal.existingFieldId) {
      const f = field(proposal.existingFieldId)
      addSubscriptions(f.topics.map((t) => t.id), false)
      return { fieldId: f.id, name: f.name, needsPlacement: true }
    }
    const topics = proposal.topics.filter((t) => selected.some((s) => sameText(s, t)))
    if (topics.length === 0) throw new ApiError(409, 'En az bir konu seç.')
    const fieldId = `demo-field-${fields.length + 1}`
    fields.push({
      id: fieldId,
      slug: 'kubernetes',
      name: proposal.name ?? '',
      description: proposal.description,
      topics: topics.map((name, i) => ({ id: `${fieldId}-t${i + 1}`, slug: `t${i + 1}`, name })),
    })
    addSubscriptions(fields[fields.length - 1].topics.map((t) => t.id), true)
    return { fieldId, name: proposal.name ?? '', needsPlacement: false }
  },
}
