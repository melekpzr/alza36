import {
  DEMO_FIELDS, DEMO_HISTORY, DEMO_INITIAL_TOPICS, DEMO_KUBERNETES, DEMO_PLACEMENT_QUESTIONS, DEMO_QUESTIONS_FIELD,
} from './demoCatalog'
import { DEMO_QUESTIONS, type DemoQuestion } from './demoQuestions'
import { t } from '../i18n'
import { hhmm, localIsoDate } from '../time'
import { ApiError, messageForCode } from './errors'
import { DEFAULT_LEVEL, placementLevel, type Evidence } from './placementLevel'
import type {
  AnswerResult, Api, ChatTurn, Conversation, CreditBalance, DailySet, Field, FieldProposal, FieldSettings, MyField, Progress,
  ProgressDay,
  TopicSubscription,
} from './types'

// Demo mode: runs in the browser without a backend. Data lives as long as the page is open.
// Simplifications: only the first step of spaced repetition is shown (every answer comes back tomorrow);
// daily sample questions exist only in the Microservices field; canned texts replace the AI.

const DAILY_FOLLOW_UPS = 15
const DEFAULT_SETTINGS: FieldSettings = { notifyAt: '08:00', notificationsEnabled: true, dailySize: 5 }
const DEMO_REPLY = t.demo.followUpReply
const DEMO_AI_ONLY_KUBERNETES = t.demo.onlyKubernetes
const NOT_FOUND = 404
const CONFLICT = 409
const TOO_MANY_REQUESTS = 429
const SERVICE_UNAVAILABLE = 503
/** Simulated network and AI latency, so the demo feels like the real app. */
const LATENCY_MS = {
  instant: 100,
  quick: 150,
  read: 200,
  write: 250,
  grade: 400,
  accept: 500,
  reply: 600,
  explain: 700,
  propose: 1200,
}
const DEFAULT_TOPIC_LEVEL = 3
const WEEK_DAYS = 7
/** Sample credits: the demo has no AI, so the numbers never change. */
const DEMO_CREDITS = { plan: 'free', limit: 1000, used: 180 }

/** The same error the backend would send: status, translated text and code. */
const apiError = (status: number, code: string) => new ApiError(status, messageForCode(code) ?? t.errors.generic, code)

// ---------- durum ----------
const fields: Field[] = structuredClone(DEMO_FIELDS)
const answers = new Map<string, AnswerResult>()
const threads = new Map<string, ChatTurn[]>()
const settings = new Map<string, FieldSettings>()
const proposals = new Map<string, FieldProposal>()
let followUpsUsed = 0
let subscriptions: TopicSubscription[] = DEMO_INITIAL_TOPICS.map((topicId) => ({ topicId, level: DEFAULT_TOPIC_LEVEL, placed: true }))

// ---------- helpers ----------
const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms))
const sameText = (a: string, b: string) => a.trim().toLocaleLowerCase(t.locale) === b.trim().toLocaleLowerCase(t.locale)

function isoDate(daysFromToday: number): string {
  const d = new Date()
  d.setDate(d.getDate() + daysFromToday)
  return localIsoDate(d)
}

const allTopics = () => fields.flatMap((f) => f.topics.map((topic) => ({ ...topic, fieldId: f.id })))
const topicName = (id: string) => allTopics().find((topic) => topic.id === id)?.name ?? ''
const fieldOf = (topicId: string) => allTopics().find((topic) => topic.id === topicId)?.fieldId
const unplacedTopics = () => subscriptions.filter((s) => !s.placed).map((s) => s.topicId)
const subscribedFieldIds = () => [...new Set(subscriptions.map((s) => fieldOf(s.topicId)).filter(Boolean))] as string[]

function field(id: string): Field {
  const f = fields.find((x) => x.id === id)
  if (!f) throw apiError(NOT_FOUND, 'FIELD_NOT_FOUND')
  return f
}

function question(id: string): DemoQuestion {
  const q = DEMO_QUESTIONS.find((x) => x.id === id)
  if (!q) throw apiError(NOT_FOUND, 'QUESTION_NOT_FOUND')
  return q
}

function requireAnswered(id: string) {
  if (!answers.has(id)) throw apiError(CONFLICT, 'ANSWER_BEFORE_EXPLANATION')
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

/** Today's answers plus the sample history, newest first. */
function answerDays(): ProgressDay[] {
  const todays = [...answers.values()]
  const today = { date: isoDate(0), answered: todays.length, correct: todays.filter((a) => a.correct).length }
  const past = DEMO_HISTORY.map(({ daysAgo, answered, correct }) => ({ date: isoDate(-daysAgo), answered, correct }))
  return [today, ...past].filter((d) => d.answered > 0)
}

function streakOf(days: ProgressDay[]): number {
  const active = new Set(days.map((d) => d.date))
  let offset = active.has(isoDate(0)) ? 0 : 1
  let streak = 0
  while (active.has(isoDate(-offset))) {
    streak++
    offset++
  }
  return streak
}

function longestStreakOf(days: ProgressDay[]): number {
  const active = new Set(days.map((d) => d.date))
  let longest = 0
  let run = 0
  for (let offset = Math.max(0, ...DEMO_HISTORY.map((h) => h.daysAgo)); offset >= 0; offset--) {
    run = active.has(isoDate(-offset)) ? run + 1 : 0
    longest = Math.max(longest, run)
  }
  return longest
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
    await wait(LATENCY_MS.read)
    return subscribedFieldIds()
      .map(myField)
      .sort((a, b) => a.name.localeCompare(b.name, 'tr'))
  },

  async credits(): Promise<CreditBalance> {
    await wait(LATENCY_MS.read)
    const today = new Date()
    const renewsOn = localIsoDate(new Date(today.getFullYear(), today.getMonth() + 1, 1))
    return { ...DEMO_CREDITS, remaining: DEMO_CREDITS.limit - DEMO_CREDITS.used, renewsOn }
  },

  async progress(): Promise<Progress> {
    await wait(LATENCY_MS.read)
    const days = answerDays()
    const byDate = new Map(days.map((d) => [d.date, d]))
    const week = Array.from({ length: WEEK_DAYS }, (_, i) => {
      const date = isoDate(i - (WEEK_DAYS - 1))
      return byDate.get(date) ?? { date, answered: 0, correct: 0 }
    })
    const todays = [...answers.values()]
    return {
      streak: streakOf(days),
      answeredToday: todays.length > 0,
      longestStreak: longestStreakOf(days),
      totalAnswered: days.reduce((sum, d) => sum + d.answered, 0),
      totalCorrect: days.reduce((sum, d) => sum + d.correct, 0),
      week,
      fields: subscribedFieldIds()
        .map((fieldId) => {
          const counted = fieldId === DEMO_QUESTIONS_FIELD
          return {
            fieldId,
            name: field(fieldId).name,
            answered: counted ? todays.length : 0,
            correct: counted ? todays.filter((a) => a.correct).length : 0,
          }
        })
        .sort((a, b) => a.name.localeCompare(b.name, 'tr')),
    }
  },

  async updateFieldSettings(fieldId, next) {
    await wait(LATENCY_MS.read)
    settings.set(fieldId, { ...next, notifyAt: hhmm(next.notifyAt) })
    return myField(fieldId)
  },

  async dailySet(fieldId): Promise<DailySet> {
    await wait(LATENCY_MS.write)
    const questions = questionsOf(fieldId)
    return {
      id: `demo-${fieldId}`,
      fieldId,
      fieldName: field(fieldId).name,
      date: isoDate(0),
      completed: questions.length > 0 && questions.every((q) => answers.has(q.id)),
      preparing: false,
      outOfCredits: false,
      questions: questions.map(({ id, type, difficulty, prompt, options }) => ({
        id, type, difficulty, prompt, options, answered: answers.get(id) ?? null,
      })),
    }
  },

  async answer(questionId, givenAnswer) {
    await wait(LATENCY_MS.read)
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
    await wait(LATENCY_MS.quick)
  },

  async explanation(questionId, depth) {
    requireAnswered(questionId)
    await wait(LATENCY_MS.explain)
    const { tutor } = question(questionId)
    return { depth, text: depth === 'SIMPLE' ? tutor.simple : tutor.deeper }
  },

  async conversation(questionId) {
    await wait(LATENCY_MS.quick)
    return conversationOf(questionId)
  },

  async ask(questionId, message) {
    requireAnswered(questionId)
    if (followUpsUsed >= DAILY_FOLLOW_UPS) {
      throw apiError(TOO_MANY_REQUESTS, 'FOLLOW_UP_LIMIT_REACHED')
    }
    await wait(LATENCY_MS.reply)
    followUpsUsed++
    const thread = threads.get(questionId) ?? []
    threads.set(questionId, [...thread, { role: 'USER', text: message }, { role: 'TUTOR', text: DEMO_REPLY }])
    return conversationOf(questionId)
  },

  async fields() {
    await wait(LATENCY_MS.quick)
    return fields
  },

  async subscriptions() {
    await wait(LATENCY_MS.instant)
    return subscriptions
  },

  async deleteField(fieldId) {
    await wait(LATENCY_MS.write)
    const f = field(fieldId)
    const topicIds = new Set(f.topics.map((topic) => topic.id))
    subscriptions = subscriptions.filter((s) => !topicIds.has(s.topicId))
    settings.delete(fieldId)
    fields.splice(fields.indexOf(f), 1)
  },

  async deleteTopic(topicId) {
    await wait(LATENCY_MS.write)
    const f = field(fieldOf(topicId) ?? '')
    if (f.topics.length <= 1) throw apiError(CONFLICT, 'LAST_TOPIC')
    f.topics = f.topics.filter((topic) => topic.id !== topicId)
    subscriptions = subscriptions.filter((s) => s.topicId !== topicId)
  },

  async changeTopic(topicId, name) {
    // No AI in the demo: every subject is accepted as typed
    await wait(LATENCY_MS.propose)
    const f = field(fieldOf(topicId) ?? '')
    const trimmed = name.trim()
    if (f.topics.some((topic) => topic.id !== topicId && sameText(topic.name, trimmed))) {
      throw apiError(CONFLICT, 'TOPIC_NAME_TAKEN')
    }
    const topic = f.topics.find((x) => x.id === topicId)!
    topic.name = trimmed
    return { ...topic }
  },

  async saveSubscriptions(topicIds) {
    await wait(LATENCY_MS.write)
    subscriptions = topicIds.map(
      (topicId) => subscriptions.find((s) => s.topicId === topicId) ?? { topicId, level: DEFAULT_LEVEL, placed: false },
    )
    return subscriptions
  },

  async placement() {
    await wait(LATENCY_MS.write)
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
    await wait(LATENCY_MS.grade)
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
    await wait(LATENCY_MS.propose)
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
      throw new ApiError(SERVICE_UNAVAILABLE, DEMO_AI_ONLY_KUBERNETES)
    }
    proposals.set(id, proposal)
    return proposal
  },

  async acceptProposal(proposalId, selected) {
    await wait(LATENCY_MS.accept)
    const proposal = proposals.get(proposalId)
    if (!proposal) throw apiError(NOT_FOUND, 'PENDING_PROPOSAL_NOT_FOUND')
    proposals.delete(proposalId)

    if (proposal.status === 'EXISTING' && proposal.existingFieldId) {
      const f = field(proposal.existingFieldId)
      addSubscriptions(f.topics.map((topic) => topic.id), false)
      return { fieldId: f.id, name: f.name, needsPlacement: true }
    }
    const topics = proposal.topics.filter((topic) => selected.some((s) => sameText(s, topic)))
    if (topics.length === 0) throw apiError(CONFLICT, 'NO_TOPIC_SELECTED')
    const fieldId = `demo-field-${fields.length + 1}`
    fields.push({
      id: fieldId,
      slug: 'kubernetes',
      name: proposal.name ?? '',
      description: proposal.description,
      topics: topics.map((name, i) => ({ id: `${fieldId}-t${i + 1}`, slug: `t${i + 1}`, name })),
    })
    addSubscriptions(fields[fields.length - 1].topics.map((topic) => topic.id), true)
    return { fieldId, name: proposal.name ?? '', needsPlacement: false }
  },
}
