import { useCallback, useEffect, useState } from 'react'
import { api, type AnswerResult, type DailySet, type QuestionView } from '../api'
import { Fish } from '../components/Fish'
import { Loadable } from '../components/Loadable'
import { ProgressStrip, type SegmentState } from '../components/ProgressStrip'
import { QuestionCard } from '../components/QuestionCard'
import { Summary } from '../components/Summary'
import { formatDayHeading } from '../dates'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'
import { t } from '../i18n'

const firstOpenIndex = (questions: QuestionView[]) => {
  const i = questions.findIndex((q) => !q.answered)
  return i === -1 ? questions.length : i
}

function segmentsOf(questions: QuestionView[], current: number): SegmentState[] {
  return questions.map((q, i) => {
    if (q.answered) return q.answered.correct ? 'right' : 'wrong'
    return i === current ? 'current' : 'todo'
  })
}

/** How often an empty set is asked for again while its questions are generated. */
const POLL_MS = 15_000
/** Generation takes a few minutes at most; after this the screen stops asking and offers a retry. */
const MAX_WAIT_MS = 10 * 60_000

/**
 * A field's questions for the day: answer one by one, then a summary. Opened by clicking the notification.
 * Opening it is what starts question generation; while the first questions are prepared the screen checks again
 * on its own.
 */
export function FieldScreen({ fieldId }: { fieldId: string }) {
  const load = useCallback(() => api.dailySet(fieldId), [fieldId])
  const { state, reload, refresh, update } = useLoad(load, t.errors.loadQuestions)
  const [gaveUp, setGaveUp] = useState(false)
  // Empty: generation was just requested (it is recorded a moment after the set). Preparing: the set is short and
  // more questions are on their way. Out of credits: nothing is on its way, so there is nothing to wait for.
  const waiting =
    state.status === 'ready' &&
    !state.data.outOfCredits &&
    (state.data.preparing || state.data.questions.length === 0) &&
    !gaveUp

  useEffect(() => {
    if (!waiting) return
    const started = Date.now()
    const timer = setInterval(() => {
      if (Date.now() - started > MAX_WAIT_MS) {
        clearInterval(timer)
        setGaveUp(true)
      } else {
        void refresh()
      }
    }, POLL_MS)
    return () => clearInterval(timer)
  }, [waiting, refresh])

  return (
    <Loadable state={state} loadingText={t.field.loading} errorTitle={t.field.failed} onRetry={reload}>
      {(set) => (
        <DailySetView
          key={set.id}
          set={set}
          gaveUp={gaveUp}
          onRetry={() => {
            setGaveUp(false)
            void reload()
          }}
          onAnswered={(questionId, result) =>
            update((s) => ({
              ...s,
              questions: s.questions.map((q) => (q.id === questionId ? { ...q, answered: result } : q)),
            }))
          }
        />
      )}
    </Loadable>
  )
}

interface ViewProps {
  set: DailySet
  /** The questions did not arrive in time; the screen stopped checking. */
  gaveUp: boolean
  onRetry: () => void
  onAnswered: (questionId: string, result: AnswerResult) => void
}

function DailySetView({ set, gaveUp, onRetry, onAnswered }: ViewProps) {
  // The question shown; once answered it stays until "Next question" is pressed.
  const [index, setIndex] = useState(() => firstOpenIndex(set.questions))
  const { questions } = set
  const answered = questions.filter((q) => q.answered).length

  function next() {
    const i = questions.findIndex((q, j) => j > index && !q.answered)
    setIndex(i === -1 ? questions.length : i)
    window.scrollTo({ top: 0 })
  }

  return (
    <div className="screen">
      <div className="screen-head">
        <p className="day">{formatDayHeading(set.date)}</p>
        <div className="title-row">
          <h2 className="screen-title">{set.fieldName}</h2>
          <a className="quiet-link" href={hrefOf({ name: 'fieldSettings', fieldId: set.fieldId })}>
            {t.common.settings}
          </a>
        </div>
        {questions.length > 0 && (
          <ProgressStrip
            segments={segmentsOf(questions, index)}
            label={t.field.progress(answered, questions.length)}
          />
        )}
        {questions.length > 0 && set.outOfCredits && <p className="muted">{t.field.fewerQuestions}</p>}
      </div>

      {questions.length === 0 && set.outOfCredits ? (
        <div className="state waiting-state" role="status">
          <Fish className="state-fish" />
          <h2>{t.field.outOfCreditsTitle}</h2>
          <p>{t.field.outOfCredits}</p>
        </div>
      ) : questions.length === 0 || (set.preparing && !gaveUp) ? (
        <div className="state waiting-state" aria-live="polite">
          <Fish className={gaveUp ? 'state-fish' : 'state-fish waiting-fish'} />
          <h2>{gaveUp ? t.field.notReadyTitle : t.field.preparingTitle}</h2>
          <p>{gaveUp ? t.field.notReady : t.field.preparing}</p>
          {gaveUp && (
            <button type="button" className="primary" onClick={onRetry}>
              {t.common.retry}
            </button>
          )}
        </div>
      ) : index < questions.length ? (
        <QuestionCard
          key={questions[index].id}
          question={questions[index]}
          position={{ index, total: questions.length }}
          today={set.date}
          isLast={index === questions.length - 1}
          onAnswered={(result) => onAnswered(questions[index].id, result)}
          onNext={next}
        />
      ) : (
        <Summary fieldId={set.fieldId} questions={questions} today={set.date} />
      )}
    </div>
  )
}
