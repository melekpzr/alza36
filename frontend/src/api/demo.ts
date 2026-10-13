import { DEMO_QUESTIONS } from './demoQuestions'
import type { AnswerResult, Api, DailySet } from './types'

// Demo modu: backend olmadan, tarayıcı içinde çalışır. Cevaplar sayfa açık kaldığı
// sürece tutulur; aralıklı tekrar yerine SM-2'nin ilk adımı gösterilir
// (doğru → 1 gün sonra, yanlış → yarın tekrar).

const answers = new Map<string, AnswerResult & { givenAnswer: string }>()

function isoDate(daysFromToday: number): string {
  const d = new Date()
  d.setDate(d.getDate() + daysFromToday)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const wait = (ms: number) => new Promise((r) => setTimeout(r, ms))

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

  async answer(questionId, given) {
    await wait(200)
    const previous = answers.get(questionId)
    if (previous) return previous
    const q = DEMO_QUESTIONS.find((x) => x.id === questionId)
    if (!q) throw new Error('Soru bulunamadı.')
    const correct = given.trim().toLocaleLowerCase('tr') === q.correctAnswer.toLocaleLowerCase('tr')
    const result = {
      correct,
      correctAnswer: q.correctAnswer,
      explanation: q.explanation,
      nextReview: isoDate(1),
      givenAnswer: given,
    }
    answers.set(questionId, result)
    return result
  },

  async flag() {
    await wait(150)
  },
}
