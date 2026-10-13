import type { QuestionView } from '../api'

interface Props {
  questions: QuestionView[]
  currentIndex: number | null
}

/** Her soru bir parça: doğru, yanlış, şimdiki ya da sırada. */
export function ProgressStrip({ questions, currentIndex }: Props) {
  const answered = questions.filter((q) => q.answered).length
  return (
    <ol className="progress" aria-label={`${questions.length} sorudan ${answered} tanesi cevaplandı`}>
      {questions.map((q, i) => {
        const state = q.answered
          ? q.answered.correct ? 'right' : 'wrong'
          : i === currentIndex ? 'current' : 'todo'
        return <li key={q.id} data-state={state} />
      })}
    </ol>
  )
}
