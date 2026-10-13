// Backend'deki kayıtların (record) TypeScript karşılıkları.

export type QuestionType = 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'SCENARIO' | 'OPEN_ENDED'

/** Bir cevabın sonucu. Cevap gönderince ve günün seti yeniden yüklenince aynı biçimde gelir. */
export interface AnswerResult {
  correct: boolean
  givenAnswer: string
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
  answered: AnswerResult | null
}

export interface DailySet {
  id: string
  date: string
  completed: boolean
  questions: QuestionView[]
}

export type Depth = 'SIMPLE' | 'DEEPER'

export interface Explanation {
  depth: Depth
  text: string
}

export interface ChatTurn {
  role: 'USER' | 'TUTOR'
  text: string
}

export interface Conversation {
  turns: ChatTurn[]
  remainingToday: number
}

export interface Api {
  /** true ise örnek veriyle, tarayıcı içinde çalışıyoruz. */
  readonly demo: boolean
  dailySet(): Promise<DailySet>
  answer(questionId: string, answer: string): Promise<AnswerResult>
  flag(questionId: string): Promise<void>
  explanation(questionId: string, depth: Depth): Promise<Explanation>
  conversation(questionId: string): Promise<Conversation>
  ask(questionId: string, message: string): Promise<Conversation>
}
