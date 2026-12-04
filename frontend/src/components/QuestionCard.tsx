import { useState } from 'react'
import { api, type AnswerResult, type QuestionView } from '../api'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { AnswerFeedback } from './AnswerFeedback'
import { FlagButton } from './FlagButton'
import { OptionList } from './OptionList'
import { TutorSection } from './TutorSection'
import { t } from '../i18n'

interface Props {
  question: QuestionView
  position: { index: number; total: number }
  today: string
  isLast: boolean
  onAnswered: (result: AnswerResult) => void
  onNext: () => void
}

export function QuestionCard({ question, position, today, isLast, onAnswered, onNext }: Props) {
  const [selected, setSelected] = useState<string | null>(question.answered?.givenAnswer ?? null)
  const submit = useAsyncAction(api.answer)
  const result = question.answered
  const titleId = `q-${question.id}`

  async function check() {
    if (!selected) return
    const answer = await submit.run(question.id, selected)
    if (answer) onAnswered(answer)
  }

  return (
    <section className="question" aria-labelledby={titleId}>
      <p className="question-meta">{t.question.position(position.index + 1, position.total)}</p>
      <h2 className="prompt" id={titleId}>
        {question.prompt}
      </h2>

      <OptionList
        labelledBy={titleId}
        options={question.options}
        selected={selected}
        result={result}
        disabled={!!result || submit.pending}
        onSelect={setSelected}
      />

      {result && <AnswerFeedback result={result} today={today} />}
      {result && <TutorSection questionId={question.id} />}
      {submit.error && <p className="error-text" role="alert">{submit.error}</p>}

      <div className="actions">
        {result ? (
          <button type="button" className="primary" onClick={onNext}>
            {isLast ? t.question.summary : t.question.next}
          </button>
        ) : (
          <button type="button" className="primary" disabled={!selected || submit.pending} onClick={check}>
            {submit.pending ? t.question.checking : t.question.check}
          </button>
        )}
        <FlagButton questionId={question.id} />
      </div>
    </section>
  )
}
