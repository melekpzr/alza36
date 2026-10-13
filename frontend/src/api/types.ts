// Backend'deki kayıtların (record) TypeScript karşılıkları.

export type QuestionType = 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'SCENARIO' | 'OPEN_ENDED'

/** Bir sorunun bugün verilmiş cevabının sonucu. */
export interface AnswerResult {
  correct: boolean
  correctAnswer: string
  explanation: string
  /** Bir sonraki tekrar tarihi, YYYY-MM-DD */
  nextReview: string
}

export interface QuestionView {
  id: string
  type: QuestionType
  difficulty: number
  prompt: string
  options: string[]
  /** Bugün cevaplandıysa sonucu; sayfa yenilense de kaldığın yerden devam edersin. */
  answered: (AnswerResult & { givenAnswer: string }) | null
}

export interface DailySet {
  id: string
  date: string
  completed: boolean
  questions: QuestionView[]
}

export interface Api {
  /** true ise örnek veriyle, tarayıcı içinde çalışıyoruz. */
  readonly demo: boolean
  dailySet(): Promise<DailySet>
  answer(questionId: string, answer: string): Promise<AnswerResult>
  flag(questionId: string): Promise<void>
}
