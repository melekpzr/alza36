import { useState, type FormEvent } from 'react'
import { api, type AcceptedField, type FieldProposal } from '../api'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { hrefOf, navigate } from '../hooks/useRoute'

const MAX_REQUEST_LENGTH = 80

/**
 * Kendi alanını iste: kullanıcı bir alan yazar, AI değerlendirir ve konu önerir,
 * kullanıcı istemediği konuları çıkarıp alanı ekler.
 */
export function NewFieldScreen({ onSubscriptionsChanged }: { onSubscriptionsChanged: () => void }) {
  const [request, setRequest] = useState('')
  const [proposal, setProposal] = useState<FieldProposal | null>(null)
  const [added, setAdded] = useState<AcceptedField | null>(null)
  const propose = useAsyncAction(api.proposeField)

  async function submit(event: FormEvent) {
    event.preventDefault()
    const text = request.trim()
    if (!text) return
    setProposal(null)
    const result = await propose.run(text)
    if (result) setProposal(result)
  }

  function onAccepted(result: AcceptedField) {
    onSubscriptionsChanged()
    if (result.needsPlacement) {
      navigate({ name: 'placement' })
    } else {
      setAdded(result)
    }
  }

  if (added) {
    return (
      <div className="screen">
        <div className="screen-head">
          <h2 className="screen-title">{added.name} eklendi</h2>
          <p className="lead">
            Sorular şu an hazırlanıyor ve birkaç dakika içinde hazır olur. Bildirim saatini alanın ayarlarından
            seçebilirsin.
          </p>
        </div>
        <div className="actions">
          <a className="primary" href={hrefOf({ name: 'home' })}>
            Alanlarına dön
          </a>
          <a className="quiet-link" href={hrefOf({ name: 'fieldSettings', fieldId: added.fieldId })}>
            Bildirim saatini ayarla
          </a>
        </div>
      </div>
    )
  }

  return (
    <div className="screen">
      <form className="screen-head" onSubmit={submit}>
        <h2 className="screen-title">Ne hatırlamak istiyorsun?</h2>
        <p className="lead">
          Bir alan yaz; konularını biz önerelim. Örneğin Kubernetes, okul öncesi eğitim ya da muhasebe standartları.
        </p>
        <label className="sr-only" htmlFor="field-request">
          Alan adı
        </label>
        <div className="request-row">
          <input
            id="field-request"
            type="text"
            className="text-input"
            maxLength={MAX_REQUEST_LENGTH}
            placeholder="Örneğin: Kubernetes"
            value={request}
            onChange={(e) => setRequest(e.target.value)}
            disabled={propose.pending}
          />
          <button type="submit" className="primary" disabled={!request.trim() || propose.pending}>
            {propose.pending ? 'Hazırlanıyor…' : 'Konuları öner'}
          </button>
        </div>
        {propose.error && <p className="error-text" role="alert">{propose.error}</p>}
      </form>

      {proposal && <ProposalView key={proposal.id} proposal={proposal} onAccepted={onAccepted} />}
    </div>
  )
}

function ProposalView({ proposal, onAccepted }: { proposal: FieldProposal; onAccepted: (r: AcceptedField) => void }) {
  const [selected, setSelected] = useState(() => new Set(proposal.topics))
  const accept = useAsyncAction(api.acceptProposal)

  async function add() {
    const result = await accept.run(proposal.id, [...selected])
    if (result) onAccepted(result)
  }

  function toggle(topic: string) {
    setSelected((prev) => {
      const next = new Set(prev)
      if (next.has(topic)) {
        next.delete(topic)
      } else {
        next.add(topic)
      }
      return next
    })
  }

  if (proposal.status === 'REJECTED') {
    return (
      <p className="notice" role="status">
        {proposal.reason}
      </p>
    )
  }

  const isNew = proposal.status === 'NEW'
  return (
    <section className="proposal" aria-labelledby="proposal-name">
      {!isNew && <p className="muted">Bu alan zaten var:</p>}
      <h3 id="proposal-name" className="proposal-name">
        {proposal.name}
      </h3>
      {proposal.description && <p className="lead">{proposal.description}</p>}

      {isNew && (
        <fieldset className="field">
          <legend>Konular</legend>
          <div className="topics">
            {proposal.topics.map((topic, i) => (
              <label key={topic} className="topic" data-checked={selected.has(topic)}>
                <input type="checkbox" id={`proposal-topic-${i}`} checked={selected.has(topic)} onChange={() => toggle(topic)} />
                <span className="topic-name">{topic}</span>
              </label>
            ))}
          </div>
        </fieldset>
      )}

      <div className="actions">
        <button type="button" className="primary" disabled={(isNew && selected.size === 0) || accept.pending} onClick={add}>
          {accept.pending ? 'Ekleniyor…' : isNew ? `Alanı ekle (${selected.size} konu)` : `${proposal.name} alanını ekle`}
        </button>
      </div>
      {accept.error && <p className="error-text" role="alert">{accept.error}</p>}
    </section>
  )
}
