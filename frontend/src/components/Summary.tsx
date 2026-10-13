import type { QuestionView } from '../api'
import { formatNextReview } from '../dates'
import { TutorSection } from './TutorSection'

interface Props {
  questions: QuestionView[]
  today: string
}

function lead(correct: number, total: number): string {
  if (correct === total) return 'Hepsini hatırladın. Bu sorular artık daha seyrek gelecek.'
  if (correct === 0) return 'Bugün zor bir gündü. Bilemediğin sorular yarın tekrar gelecek, ikinci seferde çok daha kolay olur.'
  return 'Bildiklerin daha seyrek, bilemediklerin yarın tekrar gelecek. Açıklamalara aşağıdan tekrar bakabilirsin.'
}

export function Summary({ questions, today }: Props) {
  const correct = questions.filter((q) => q.answered?.correct).length
  return (
    <section className="summary" aria-labelledby="summary-title">
      <h2 className="score" id="summary-title">
        Bugün {questions.length} soruda {correct} doğru
      </h2>
      <p className="summary-lead">{lead(correct, questions.length)}</p>

      <ul className="recap">
        {questions.map((q) => {
          const a = q.answered!
          return (
            <li key={q.id}>
              <details>
                <summary>
                  <span className="recap-mark" data-correct={a.correct} aria-label={a.correct ? 'Doğru' : 'Yanlış'}>
                    {a.correct ? '✓' : '✗'}
                  </span>
                  <span className="recap-prompt">{q.prompt}</span>
                  <span className="recap-when">Tekrar: {formatNextReview(a.nextReview, today)}</span>
                </summary>
                <div className="recap-body">
                  <p>
                    <span className="marked">{a.correctAnswer}</span>
                  </p>
                  <p>{a.explanation}</p>
                  <TutorSection questionId={q.id} />
                </div>
              </details>
            </li>
          )
        })}
      </ul>

      <p className="summary-lead">Yarın sabah yeni sorular hazır olacak.</p>
    </section>
  )
}
