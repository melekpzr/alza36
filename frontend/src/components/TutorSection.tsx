import { useState, type FormEvent } from 'react'
import { api, type Conversation, type Explanation } from '../api'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { RichText } from './RichText'

const MAX_MESSAGE_LENGTH = 500

const HEADINGS: Record<Explanation['depth'], string> = {
  SIMPLE: 'Basitçe',
  DEEPER: 'Biraz daha derin',
}

/**
 * "Bana anlat": cevaplanmış bir soruyu önce basitçe, istenirse daha derin anlatır;
 * altında takip sorusu sorulabilir. Soru ekranında ve günün özetinde aynı bileşen kullanılır.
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
        Bana basitçe anlat
      </button>
    )
  }

  const remaining = conversation?.remainingToday ?? 0

  return (
    <section className="tutor" aria-label="Anlatım" aria-busy={explain.pending}>
      {explanations.map((e) => (
        <div key={e.depth} className="tutor-block">
          <h3>{HEADINGS[e.depth]}</h3>
          <RichText text={e.text} />
        </div>
      ))}

      {explain.pending && <p className="muted">Anlatım hazırlanıyor…</p>}
      {explain.error && <p className="error-text" role="alert">{explain.error}</p>}
      {explain.error && explanations.length === 0 && (
        <button type="button" className="secondary" onClick={start}>
          Tekrar dene
        </button>
      )}

      {explanations.length > 0 && !hasDeeper && !explain.pending && (
        <button type="button" className="secondary" onClick={() => showExplanation('DEEPER')}>
          Daha derinine in
        </button>
      )}

      {conversation && explanations.length > 0 && (
        <div className="chat">
          {conversation.turns.length > 0 && (
            <ol className="chat-turns">
              {conversation.turns.map((turn, i) => (
                <li key={i} data-role={turn.role}>
                  <span className="chat-who">{turn.role === 'USER' ? 'Sen' : 'Hatırla'}</span>
                  <RichText text={turn.text} />
                </li>
              ))}
            </ol>
          )}

          <form className="ask" onSubmit={submit}>
            <label htmlFor={`ask-${questionId}`}>Takıldığın bir yer var mı?</label>
            <textarea
              id={`ask-${questionId}`}
              rows={2}
              maxLength={MAX_MESSAGE_LENGTH}
              placeholder="Örneğin: Half-open durumunda kaç deneme çağrısı yapılır?"
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              disabled={ask.pending || remaining === 0}
            />
            <div className="ask-row">
              <span className="muted">
                {remaining > 0 ? `Bugün ${remaining} soru hakkın kaldı.` : 'Bugünkü soru hakkın doldu.'}
              </span>
              <button type="submit" className="primary small" disabled={ask.pending || !draft.trim() || remaining === 0}>
                {ask.pending ? 'Cevap yazılıyor…' : 'Sor'}
              </button>
            </div>
            {ask.error && <p className="error-text" role="alert">{ask.error}</p>}
          </form>
        </div>
      )}
    </section>
  )
}
