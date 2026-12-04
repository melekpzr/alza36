import { api, type QuestionView } from '../api'
import { formatNextReview } from '../dates'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'
import { nextField, remainingToday } from '../today'
import { Fish } from './Fish'
import { TutorSection } from './TutorSection'
import { t } from '../i18n'

interface Props {
  fieldId: string
  questions: QuestionView[]
  today: string
}

const RIGHT_MARK = '✓'
const WRONG_MARK = '✗'

function lead(correct: number, total: number): string {
  if (correct === total) return t.summary.allCorrect
  if (correct === 0) return t.summary.noneCorrect
  return t.summary.someCorrect
}

/** The end of a field's set: the score, the streak, where to go next and every question with its next review. */
export function Summary({ fieldId, questions, today }: Props) {
  const correct = questions.filter((q) => q.answered?.correct).length
  return (
    <section className="summary" aria-labelledby="summary-title">
      <div className="done-head">
        <Fish className="done-fish" />
        <h2 className="score" id="summary-title">
          {t.summary.score(correct, questions.length)}
        </h2>
        <p className="summary-lead">{lead(correct, questions.length)}</p>
      </div>

      <DayStats fieldId={fieldId} correct={correct} total={questions.length} />

      <h3 className="panel-title">{t.summary.recapTitle}</h3>
      <ul className="recap">
        {questions.map((q) => {
          const a = q.answered!
          return (
            <li key={q.id} data-correct={a.correct}>
              <details>
                <summary>
                  <span className="recap-mark" data-correct={a.correct} aria-label={a.correct ? t.summary.correctMark : t.summary.wrongMark}>
                    {a.correct ? RIGHT_MARK : WRONG_MARK}
                  </span>
                  <span className="recap-prompt">{q.prompt}</span>
                  <span className="recap-when">{t.summary.review(formatNextReview(a.nextReview, today))}</span>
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

      <p className="summary-lead">{t.summary.tomorrow}</p>
    </section>
  )
}

/** Score, streak and the questions left in other fields, with a link to the next field. */
function DayStats({ fieldId, correct, total }: { fieldId: string; correct: number; total: number }) {
  const progress = useLoad(api.progress, t.errors.loadProgress)
  const fields = useLoad(api.myFields, t.errors.loadFields)
  const others = fields.state.status === 'ready' ? fields.state.data.filter((f) => f.fieldId !== fieldId) : []
  const left = others.reduce((sum, f) => sum + remainingToday(f), 0)
  const next = nextField(others)
  return (
    <>
      <dl className="stats">
        <div className="stat">
          <dt>{t.summary.correctStat}</dt>
          <dd>{t.summary.fraction(correct, total)}</dd>
        </div>
        {progress.state.status === 'ready' && (
          <div className="stat">
            <dt>{t.summary.streakStat}</dt>
            <dd>{progress.state.data.streak}</dd>
          </div>
        )}
        {fields.state.status === 'ready' && (
          <div className="stat">
            <dt>{t.summary.remainingStat}</dt>
            <dd>{left}</dd>
          </div>
        )}
      </dl>
      {fields.state.status === 'ready' && (
        <div className="actions">
          {next ? (
            <a className="primary" href={hrefOf({ name: 'field', fieldId: next.fieldId })}>
              {t.summary.nextField(next.name)}
            </a>
          ) : (
            <a className="secondary" href={hrefOf({ name: 'home' })}>{t.summary.backHome}</a>
          )}
        </div>
      )}
    </>
  )
}
