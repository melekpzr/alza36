// TypeScript counterparts of the backend records.

export type QuestionType = 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'SCENARIO' | 'OPEN_ENDED'

/** Result of an answer. Same shape after answering and when the day's set is reloaded. */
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
  /** The result if answered today; a reload resumes where you left off. */
  answered: AnswerResult | null
}

export interface DailySet {
  id: string
  fieldId: string
  fieldName: string
  date: string
  completed: boolean
  /** Not full yet: the field's questions are still being generated; asking again later fills the set up. */
  preparing: boolean
  /** Not full, and no new questions come: the user's AI credits for the month are used up. */
  outOfCredits: boolean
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

/** The user's settings for a field. notifyAt is "HH:mm" (the server may add seconds). */
export interface FieldSettings {
  notifyAt: string
  notificationsEnabled: boolean
  dailySize: number
}

/** A field on the home screen. today: progress of today's set if it was opened. */
export interface MyField {
  fieldId: string
  name: string
  description: string | null
  topicCount: number
  settings: FieldSettings
  today: { total: number; answered: number } | null
}

/** The AI's proposal for a field request. */
export interface FieldProposal {
  id: string
  status: 'NEW' | 'EXISTING' | 'REJECTED'
  name: string | null
  description: string | null
  topics: string[]
  existingFieldId: string | null
  reason: string | null
}

/** needsPlacement: the field has questions, the placement quiz comes next. */
export interface AcceptedField {
  fieldId: string
  name: string
  needsPlacement: boolean
}

/** A selected topic. placed false means it waits for the placement quiz. */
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

/** Placement result for one topic. assessed false means the topic had no questions yet. */
export interface TopicLevel {
  topicId: string
  topicName: string
  level: number
  assessed: boolean
}

export interface ProgressDay {
  date: string
  answered: number
  correct: number
}

export interface FieldAccuracy {
  fieldId: string
  name: string
  answered: number
  correct: number
}

/**
 * The progress screen. streak: consecutive days with an answer, ending today (or yesterday while today has none).
 * week: the last seven days, oldest first, today last.
 */
export interface Progress {
  streak: number
  answeredToday: boolean
  longestStreak: number
  totalAnswered: number
  totalCorrect: number
  week: ProgressDay[]
  fields: FieldAccuracy[]
}

/**
 * The user's AI credits for this month. used can pass limit by one call (the call that crossed it is completed).
 * renewsOn: the day the credits start again ("YYYY-MM-DD").
 */
export interface CreditBalance {
  plan: string
  limit: number
  used: number
  remaining: number
  renewsOn: string
}

export interface Api {
  /** true when running in the browser with sample data. */
  readonly demo: boolean
  myFields(): Promise<MyField[]>
  progress(): Promise<Progress>
  credits(): Promise<CreditBalance>
  updateFieldSettings(fieldId: string, settings: FieldSettings): Promise<MyField>
  dailySet(fieldId: string): Promise<DailySet>
  answer(questionId: string, answer: string): Promise<AnswerResult>
  flag(questionId: string): Promise<void>
  explanation(questionId: string, depth: Depth): Promise<Explanation>
  conversation(questionId: string): Promise<Conversation>
  ask(questionId: string, message: string): Promise<Conversation>
  fields(): Promise<Field[]>
  /** Deletes one of the user's own fields with its topics, questions and history. */
  deleteField(fieldId: string): Promise<void>
  /** Deletes a topic with its questions; the field's last topic cannot be deleted. */
  deleteTopic(topicId: string): Promise<void>
  /**
   * Replaces a topic with another subject. The AI checks it fits the field first; then the old questions and
   * history go and new questions are prepared. Returns the topic with its (cleaned-up) new name.
   */
  changeTopic(topicId: string, name: string): Promise<Topic>
  subscriptions(): Promise<TopicSubscription[]>
  saveSubscriptions(topicIds: string[]): Promise<TopicSubscription[]>
  placement(): Promise<PlacementQuiz>
  submitPlacement(answers: PlacementAnswer[]): Promise<TopicLevel[]>
  proposeField(request: string): Promise<FieldProposal>
  acceptProposal(proposalId: string, topics: string[]): Promise<AcceptedField>
}
