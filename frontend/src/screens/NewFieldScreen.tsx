import { useState, type FormEvent } from 'react'
import { api, type AcceptedField, type FieldProposal } from '../api'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { hrefOf, navigate } from '../hooks/useRoute'
import { t } from '../i18n'

const MAX_REQUEST_LENGTH = 80

interface Props {
  /** Pre-filled field name, e.g. what was searched for on the fields screen. */
  initialRequest: string
  onSubscriptionsChanged: () => void
}

/**
 * Request your own field: the user types a field, the AI assesses it and proposes topics,
 * the user removes unwanted topics and adds the field.
 */
export function NewFieldScreen({ initialRequest, onSubscriptionsChanged }: Props) {
  const [request, setRequest] = useState(initialRequest)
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
          <h2 className="screen-title">{t.newField.addedTitle(added.name)}</h2>
          <p className="lead">{t.newField.addedLead}</p>
        </div>
        <div className="actions">
          <a className="primary" href={hrefOf({ name: 'home' })}>
            {t.newField.backToFields}
          </a>
          <a className="quiet-link" href={hrefOf({ name: 'fieldSettings', fieldId: added.fieldId })}>
            {t.newField.setNotificationTime}
          </a>
        </div>
      </div>
    )
  }

  return (
    <div className="screen">
      <form className="screen-head" onSubmit={submit}>
        <h2 className="screen-title">{t.newField.title}</h2>
        <p className="lead">{t.newField.lead}</p>
        <label className="sr-only" htmlFor="field-request">
          {t.newField.label}
        </label>
        <div className="request-row">
          <input
            id="field-request"
            type="text"
            className="text-input"
            maxLength={MAX_REQUEST_LENGTH}
            placeholder={t.newField.placeholder}
            value={request}
            onChange={(e) => setRequest(e.target.value)}
            disabled={propose.pending}
          />
          <button type="submit" className="primary" disabled={!request.trim() || propose.pending}>
            {propose.pending ? t.newField.proposing : t.newField.propose}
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
      {!isNew && <p className="muted">{t.newField.alreadyHave}</p>}
      <h3 id="proposal-name" className="proposal-name">
        {proposal.name}
      </h3>
      {proposal.description && <p className="lead">{proposal.description}</p>}

      {isNew && (
        <fieldset className="field">
          <legend>{t.newField.topics}</legend>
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
          {accept.pending ? t.newField.adding : isNew ? t.newField.addNew(selected.size) : t.newField.addExisting(proposal.name ?? '')}
        </button>
      </div>
      {accept.error && <p className="error-text" role="alert">{accept.error}</p>}
    </section>
  )
}
