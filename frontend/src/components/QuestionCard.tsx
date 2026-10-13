import { useState } from 'react'
import { api, type AnswerResult, type QuestionView } from '../api'
import { formatNextReview } from '../dates'

interface Props {
  question: QuestionView
  index: number
  total: number
  today: string
  isLast: boolean
  onAnswered: (result: AnswerResult & { givenAnswer: string }) => void
  onNext: () => void
}

const KEYS = ['A', 'B', 'C', 'D', 'E', 'F']

export function QuestionCard({ question, index, total, today, isLast, onAnswered, onNext }: Props) {
  const [selected, setSelected] = useState<string | null>(question.answered?.givenAnswer ?? null)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [flagState, setFlagState] = useState<'idle' | 'sending' | 'sent'>('idle')

  const result = question.answered

  async function submit() {
    if (!selected || submitting) return
    setSubmitting(true)
    setError(null)
    try {
      const r = await api.answer(question.id, selected)
      onAnswered({ ...r, givenAnswer: selected })
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Cevap gönderilemedi. Tekrar dene.')
    } finally {
      setSubmitting(false)
    }
  }

  async function flag() {
    setFlagState('sending')
    try {
      await api.flag(question.id)
      setFlagState('sent')
    } catch {
      setFlagState('idle')
    }
  }

  function optionResult(option: string): 'right' | 'wrong' | 'other' | undefined {
    if (!result) return undefined
    if (option === result.correctAnswer) return 'right'
    if (option === result.givenAnswer) return 'wrong'
    return 'other'
  }

  return (
    <section className="question" aria-labelledby={`q-${question.id}`}>
      <p className="question-meta">
        Soru {index + 1} / {total}
      </p>
      <h2 className="prompt" id={`q-${question.id}`}>
        {question.prompt}
      </h2>

      <div className="options" role="radiogroup" aria-labelledby={`q-${question.id}`}>
        {question.options.map((option, i) => {
          const r = optionResult(option)
          return (
            <button
              key={option}
              type="button"
              role="radio"
              className="option"
              aria-checked={selected === option}
              data-result={r}
              disabled={!!result || submitting}
              onClick={() => setSelected(option)}
            >
              <span className="option-key" aria-hidden="true">
                {r === 'right' ? '✓' : r === 'wrong' ? '✗' : KEYS[i]}
              </span>
              <span className="option-text">
                {r === 'right' ? <span className="marked">{option}</span> : option}
              </span>
            </button>
          )
        })}
      </div>

      {result && (
        <div className="explanation" aria-live="polite">
          <p className="verdict" data-correct={result.correct}>
            {result.correct ? 'Doğru.' : 'Bu sefer olmadı.'}
          </p>
          <p>{result.explanation}</p>
          <p className="next-review">
            {result.correct
              ? `Bu soruyu ${formatNextReview(result.nextReview, today)} tekrar göreceksin. Bildikçe aralık açılacak.`
              : `Bu soru ${formatNextReview(result.nextReview, today)} tekrar gelecek.`}
          </p>
        </div>
      )}

      {error && <p className="error-text" role="alert">{error}</p>}

      <div className="actions">
        {result ? (
          <button type="button" className="primary" onClick={onNext}>
            {isLast ? 'Özeti gör' : 'Sonraki soru'}
          </button>
        ) : (
          <button type="button" className="primary" disabled={!selected || submitting} onClick={submit}>
            {submitting ? 'Kontrol ediliyor…' : 'Cevabı kontrol et'}
          </button>
        )}
        <button type="button" className="link" onClick={flag} disabled={flagState !== 'idle'}>
          {flagState === 'sent' ? 'Bildirildi, inceleyeceğiz' : 'Bu soruda hata var'}
        </button>
      </div>
    </section>
  )
}
