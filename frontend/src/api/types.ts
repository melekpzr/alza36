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
  fieldId: string
  fieldName: string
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

export interface Topic {
  id: string
  slug: string
  name: string
}

export interface Field {
  id: string
  slug: string
  name: string
  description: string | null
  topics: Topic[]
}

/** Kullanıcının bir alan için ayarları. notifyAt "HH:mm" (sunucu saniyeyle de dönebilir). */
export interface FieldSettings {
  notifyAt: string
  notificationsEnabled: boolean
  dailySize: number
}

/** Ana ekrandaki bir alan. today: bugünün seti açıldıysa ilerlemesi. */
export interface MyField {
  fieldId: string
  name: string
  description: string | null
  topicCount: number
  settings: FieldSettings
  today: { total: number; answered: number } | null
}

/** AI'ın alan isteğine önerisi. */
export interface FieldProposal {
  id: string
  status: 'NEW' | 'EXISTING' | 'REJECTED'
  name: string | null
  description: string | null
  topics: string[]
  existingFieldId: string | null
  reason: string | null
}

/** needsPlacement: alanın soruları var, seviye testine geçilmeli. */
export interface AcceptedField {
  fieldId: string
  name: string
  needsPlacement: boolean
}

/** Seçili bir konu. placed false ise seviye testi bekliyor. */
export interface TopicSubscription {
  topicId: string
  level: number
  placed: boolean
}

export interface PlacementQuestion {
  id: string
  topicId: string
  topicName: string
  type: QuestionType
  prompt: string
  options: string[]
}

export interface PlacementQuiz {
  questions: PlacementQuestion[]
}

export interface PlacementAnswer {
  questionId: string
  answer: string
}

/** Seviye testinin bir konu için sonucu. assessed false ise konuda henüz soru yoktu. */
export interface TopicLevel {
  topicId: string
  topicName: string
  level: number
  assessed: boolean
}

export interface Api {
  /** true ise örnek veriyle, tarayıcı içinde çalışıyoruz. */
  readonly demo: boolean
  myFields(): Promise<MyField[]>
  updateFieldSettings(fieldId: string, settings: FieldSettings): Promise<MyField>
  dailySet(fieldId: string): Promise<DailySet>
  answer(questionId: string, answer: string): Promise<AnswerResult>
  flag(questionId: string): Promise<void>
  explanation(questionId: string, depth: Depth): Promise<Explanation>
  conversation(questionId: string): Promise<Conversation>
  ask(questionId: string, message: string): Promise<Conversation>
  fields(): Promise<Field[]>
  subscriptions(): Promise<TopicSubscription[]>
  saveSubscriptions(topicIds: string[]): Promise<TopicSubscription[]>
  placement(): Promise<PlacementQuiz>
  submitPlacement(answers: PlacementAnswer[]): Promise<TopicLevel[]>
  proposeField(request: string): Promise<FieldProposal>
  acceptProposal(proposalId: string, topics: string[]): Promise<AcceptedField>
}
