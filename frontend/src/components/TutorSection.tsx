import { useState, type FormEvent } from 'react'
import { api, type Conversation, type Explanation } from '../api'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { RichText } from './RichText'
import { t } from '../i18n'

const MAX_MESSAGE_LENGTH = 500

const HEADINGS: Record<Explanation['depth'], string> = {
  SIMPLE: t.tutor.simple,
  DEEPER: t.tutor.deeper,
}
const TEXTAREA_ROWS = 2

/**
 * "Explain": explains an answered question simply first, deeper on request;
 * follow-up questions can be asked below. The same component is used on the question screen and in the day's summary.
 */
export function TutorSection({ questionId }: { questionId: string }) {
  const [explanations, setExplanations] = useState<Explanation[]>([])
  const [conversation, setConversation] = useState<Conversation | null>(null)
  const [draft, setDraft] = useState('')

  const explain = useAsyncAction(api.explanation)
  const loadConversation = useAsyncAction(api.conversation)
  const ask = useAsyncAction(api.ask)

  const started = explanations.length > 0 || explain.pending
  const hasDeeper = explanations.some((e) => e.depth === 'DEEPER')

  async function showExplanation(depth: Explanation['depth']) {
    const explanation = await explain.run(questionId, depth)
    if (explanation) setExplanations((prev) => [...prev, explanation])
  }

  async function start() {
    await Promise.all([
      showExplanation('SIMPLE'),
      loadConversation.run(questionId).then((c) => c && setConversation(c)),
    ])
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    const message = draft.trim()
    if (!message) return
    const updated = await ask.run(questionId, message)
    if (updated) {
      setConversation(updated)
      setDraft('')
    }
  }

  if (!started && !explain.error) {
    return (
      <button type="button" className="secondary" onClick={start}>
        {t.tutor.start}
      </button>
    )
  }

  const remaining = conversation?.remainingToday ?? 0

  return (
    <section className="tutor" aria-label={t.tutor.label} aria-busy={explain.pending}>
      {explanations.map((e) => (
        <div key={e.depth} className="tutor-block">
          <h3>{HEADINGS[e.depth]}</h3>
          <RichText text={e.text} />
        </div>
      ))}

      {explain.pending && <p className="muted">{t.tutor.preparing}</p>}
      {explain.error && <p className="error-text" role="alert">{explain.error}</p>}
      {explain.error && explanations.length === 0 && (
        <button type="button" className="secondary" onClick={start}>
          {t.common.retry}
        </button>
      )}

      {explanations.length > 0 && !hasDeeper && !explain.pending && (
        <button type="button" className="secondary" onClick={() => showExplanation('DEEPER')}>
          {t.tutor.goDeeper}
        </button>
      )}

      {conversation && explanations.length > 0 && (
        <div className="chat">
          {conversation.turns.length > 0 && (
            <ol className="chat-turns">
              {conversation.turns.map((turn, i) => (
                <li key={i} data-role={turn.role}>
                  <span className="chat-who">{turn.role === 'USER' ? t.tutor.you : t.app.name}</span>
                  <RichText text={turn.text} />
                </li>
              ))}
            </ol>
          )}

          <form className="ask" onSubmit={submit}>
            <label htmlFor={`ask-${questionId}`}>{t.tutor.question}</label>
            <textarea
              id={`ask-${questionId}`}
              rows={TEXTAREA_ROWS}
              maxLength={MAX_MESSAGE_LENGTH}
              placeholder={t.tutor.placeholder}
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              disabled={ask.pending || remaining === 0}
            />
            <div className="ask-row">
              <span className="muted">
                {remaining > 0 ? t.tutor.remaining(remaining) : t.tutor.noneRemaining}
              </span>
              <button type="submit" className="primary small" disabled={ask.pending || !draft.trim() || remaining === 0}>
                {ask.pending ? t.tutor.answering : t.tutor.ask}
              </button>
            </div>
            {ask.error && <p className="error-text" role="alert">{ask.error}</p>}
          </form>
        </div>
      )}
    </section>
  )
}
