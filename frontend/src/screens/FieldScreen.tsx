import { useCallback, useState } from 'react'
import { api, type AnswerResult, type DailySet, type QuestionView } from '../api'
import { Loadable } from '../components/Loadable'
import { ProgressStrip, type SegmentState } from '../components/ProgressStrip'
import { QuestionCard } from '../components/QuestionCard'
import { Summary } from '../components/Summary'
import { formatDayHeading } from '../dates'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'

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

/** Bir alanın günün soruları: sırayla çöz, sonunda özet. Bildirime tıklayınca burası açılır. */
export function FieldScreen({ fieldId }: { fieldId: string }) {
  const load = useCallback(() => api.dailySet(fieldId), [fieldId])
  const { state, reload, update } = useLoad(load, 'Sorular yüklenemedi.')
  return (
    <Loadable state={state} loadingText="Günün soruları hazırlanıyor…" errorTitle="Sorular yüklenemedi" onRetry={reload}>
      {(set) => (
        <DailySetView
          key={set.id}
          set={set}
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
  onAnswered: (questionId: string, result: AnswerResult) => void
}

function DailySetView({ set, onAnswered }: ViewProps) {
  // Gösterilen soru; cevaplandıktan sonra "Sonraki soru"ya basılana kadar yerinde kalır.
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
            Ayarlar
          </a>
        </div>
        {questions.length > 0 && (
          <ProgressStrip
            segments={segmentsOf(questions, index)}
            label={`${questions.length} sorudan ${answered} tanesi cevaplandı`}
          />
        )}
      </div>

      {questions.length === 0 ? (
        <div className="state">
          <h2>Bugün için soru yok</h2>
          <p>
            Bu alanın soruları hazırlanıyor. Yeni bir alansa birkaç dakika sürebilir; hazır olduğunda sabah bildirimiyle
            haber vereceğiz.
          </p>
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
        <Summary questions={questions} today={set.date} />
      )}
    </div>
  )
}
