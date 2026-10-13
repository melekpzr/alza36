import { DEMO_FIELDS, DEMO_INITIAL_TOPICS, DEMO_PLACEMENT_QUESTIONS } from './demoCatalog'
import { DEMO_QUESTIONS, type DemoQuestion } from './demoQuestions'
import { ApiError } from './errors'
import { DEFAULT_LEVEL, placementLevel, type Evidence } from './placementLevel'
import type { AnswerResult, Api, ChatTurn, Conversation, DailySet, TopicSubscription } from './types'

// Demo modu: backend olmadan, tarayıcı içinde çalışır. Veriler sayfa açık kaldığı sürece
// tutulur. Aralıklı tekrarın yalnızca ilk adımı gösterilir (her cevaptan sonra tekrar yarın).

const DAILY_FOLLOW_UPS = 15
const DEMO_REPLY =
  'Bu deneme sürümünde takip soruları cevaplanmıyor. Gerçek uygulamada AI, sorunu bu sorunun bağlamıyla birlikte cevaplar.'

const answers = new Map<string, AnswerResult>()
const threads = new Map<string, ChatTurn[]>()
let followUpsUsed = 0
let subscriptions: TopicSubscription[] = DEMO_INITIAL_TOPICS.map((topicId) => ({ topicId, level: 3, placed: true }))

const topicName = (id: string) => DEMO_FIELDS.flatMap((f) => f.topics).find((t) => t.id === id)?.name ?? ''
const unplacedTopics = () => subscriptions.filter((s) => !s.placed).map((s) => s.topicId)

const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms))

function isoDate(daysFromToday: number): string {
  const d = new Date()
  d.setDate(d.getDate() + daysFromToday)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function question(id: string): DemoQuestion {
  const q = DEMO_QUESTIONS.find((x) => x.id === id)
  if (!q) throw new ApiError(404, 'Soru bulunamadı.')
  return q
}

function requireAnswered(id: string) {
  if (!answers.has(id)) throw new ApiError(409, 'Anlatım için önce soruyu cevapla.')
}

function conversationOf(id: string): Conversation {
  return { turns: threads.get(id) ?? [], remainingToday: DAILY_FOLLOW_UPS - followUpsUsed }
}

const sameAnswer = (a: string, b: string) => a.trim().toLocaleLowerCase('tr') === b.trim().toLocaleLowerCase('tr')

/** Demo'da günlük set sabittir; konu seçimi yalnızca seviye testini ve Konular ekranını etkiler. */

export const demoApi: Api = {
  demo: true,

  async dailySet(): Promise<DailySet> {
    await wait(250)
    return {
      id: 'demo',
      date: isoDate(0),
      completed: answers.size === DEMO_QUESTIONS.length,
      questions: DEMO_QUESTIONS.map(({ id, type, difficulty, prompt, options }) => ({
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
      correct: sameAnswer(givenAnswer, q.correctAnswer),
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
    return DEMO_FIELDS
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
        { difficulty: q.difficulty, correct: sameAnswer(answer, q.correctAnswer) },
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
}
