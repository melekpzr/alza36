import { useCallback, useState, type FormEvent } from 'react'
import { api, type Field, type Topic } from '../api'
import { Loadable } from '../components/Loadable'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'
import { navigate } from '../hooks/useRoute'
import { t } from '../i18n'

/** The backend's limit for a requested topic. */
const MAX_TOPIC_REQUEST_LENGTH = 100

interface Props {
  fieldId: string
  onSubscriptionsChanged: () => void
}

// Deleting returns nothing; these report success so the screen can tell it from a failure.
async function deleteTopic(topicId: string) {
  await api.deleteTopic(topicId)
  return true
}

async function deleteField(fieldId: string) {
  await api.deleteField(fieldId)
  return true
}

/** Editing one of the user's own fields: replacing and deleting topics, deleting the whole field. */
export function FieldEditScreen({ fieldId, onSubscriptionsChanged }: Props) {
  const load = useCallback(() => api.fields().then((fields) => fields.find((f) => f.id === fieldId) ?? null), [fieldId])
  const { state, reload, update } = useLoad(load, t.errors.loadTopics)
  return (
    <Loadable state={state} loadingText={t.fieldEdit.loading} errorTitle={t.fieldEdit.failed} onRetry={reload}>
      {(field) =>
        field ? (
          <EditView
            field={field}
            onChanged={(change) => {
              update((f) => (f ? change(f) : f))
              onSubscriptionsChanged()
            }}
            onDeleted={() => {
              onSubscriptionsChanged()
              navigate({ name: 'fields' })
            }}
          />
        ) : (
          <div className="state">
            <h2>{t.fieldEdit.notFoundTitle}</h2>
            <p>{t.fieldEdit.notFound}</p>
          </div>
        )
      }
    </Loadable>
  )
}

interface ViewProps {
  field: Field
  onChanged: (change: (field: Field) => Field) => void
  onDeleted: () => void
}

function EditView({ field, onChanged, onDeleted }: ViewProps) {
  const last = field.topics.length <= 1
  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">{t.fieldEdit.title(field.name)}</h2>
        <p className="lead">{t.fieldEdit.lead}</p>
      </div>

      <section className="panel" aria-labelledby="edit-topics-title">
        <h3 className="panel-title" id="edit-topics-title">{t.fieldEdit.topics}</h3>
        <ul className="edit-topics">
          {field.topics.map((topic) => (
            <TopicRow
              key={topic.id}
              topic={topic}
              canDelete={!last}
              onChanged={(replaced) =>
                onChanged((f) => ({ ...f, topics: f.topics.map((x) => (x.id === replaced.id ? replaced : x)) }))
              }
              onDeleted={() => onChanged((f) => ({ ...f, topics: f.topics.filter((x) => x.id !== topic.id) }))}
            />
          ))}
        </ul>
        {last && <p className="muted">{t.fieldEdit.lastTopic}</p>}
      </section>

      <DeleteField field={field} onDeleted={onDeleted} />
    </div>
  )
}

type Mode = 'view' | 'change' | 'confirmDelete'

interface RowProps {
  topic: Topic
  canDelete: boolean
  onChanged: (topic: Topic) => void
  onDeleted: () => void
}

function TopicRow({ topic, canDelete, onChanged, onDeleted }: RowProps) {
  const [mode, setMode] = useState<Mode>('view')
  const [name, setName] = useState(topic.name)
  const change = useAsyncAction(api.changeTopic)
  const [changed, setChanged] = useState(false)
  const remove = useAsyncAction(deleteTopic)
  const inputId = `topic-name-${topic.id}`

  async function submit(event: FormEvent) {
    event.preventDefault()
    const trimmed = name.trim()
    if (!trimmed || trimmed === topic.name) {
      setMode('view')
      return
    }
    const replaced = await change.run(topic.id, trimmed)
    if (replaced) {
      onChanged(replaced)
      setName(replaced.name)
      setChanged(replaced.name !== topic.name)
      setMode('view')
    }
  }

  async function confirmDelete() {
    if (await remove.run(topic.id)) onDeleted()
  }

  if (mode === 'change') {
    return (
      <li className="edit-topic">
        <form className="edit-topic-form" onSubmit={submit}>
          <label htmlFor={inputId}>{t.fieldEdit.newTopic(topic.name)}</label>
          <p className="muted">{t.fieldEdit.changeWarning}</p>
          <input
            id={inputId}
            className="text-input"
            value={name}
            maxLength={MAX_TOPIC_REQUEST_LENGTH}
            onChange={(e) => setName(e.target.value)}
            disabled={change.pending}
            autoFocus
          />
          <div className="actions">
            <button type="submit" className="primary small" disabled={!name.trim() || change.pending}>
              {change.pending ? t.fieldEdit.checking : t.fieldEdit.changeConfirm}
            </button>
            <button
              type="button"
              className="link"
              onClick={() => {
                setName(topic.name)
                setMode('view')
              }}
            >
              {t.common.cancel}
            </button>
          </div>
          {change.error && <p className="error-text" role="alert">{change.error}</p>}
        </form>
      </li>
    )
  }

  return (
    <li className="edit-topic">
      <div className="edit-topic-row">
        <span className="edit-topic-name">{topic.name}</span>
        {mode === 'view' && (
          <span className="edit-topic-actions">
            <button
              type="button"
              className="link"
              onClick={() => {
                setChanged(false)
                setMode('change')
              }}
            >
              {t.fieldEdit.change}
            </button>
            {canDelete && (
              <button type="button" className="link danger-link" onClick={() => setMode('confirmDelete')}>
                {t.fieldEdit.delete}
              </button>
            )}
          </span>
        )}
      </div>
      {changed && <p className="muted" role="status">{t.fieldEdit.changed}</p>}
      {mode === 'confirmDelete' && (
        <div className="confirm">
          <p>{t.fieldEdit.deleteTopicWarning(topic.name)}</p>
          <div className="actions">
            <button type="button" className="secondary danger" disabled={remove.pending} onClick={confirmDelete}>
              {remove.pending ? t.fieldEdit.deleting : t.fieldEdit.delete}
            </button>
            <button type="button" className="link" onClick={() => setMode('view')}>
              {t.common.cancel}
            </button>
          </div>
          {remove.error && <p className="error-text" role="alert">{remove.error}</p>}
        </div>
      )}
    </li>
  )
}

function DeleteField({ field, onDeleted }: { field: Field; onDeleted: () => void }) {
  const [confirming, setConfirming] = useState(false)
  const remove = useAsyncAction(deleteField)

  async function confirm() {
    if (await remove.run(field.id)) onDeleted()
  }

  return (
    <section className="leave" aria-labelledby="delete-field-title">
      <h3 className="panel-title" id="delete-field-title">{t.fieldEdit.deleteField}</h3>
      {confirming ? (
        <>
          <p>{t.fieldEdit.deleteFieldWarning(field.name)}</p>
          <div className="actions">
            <button type="button" className="secondary danger" disabled={remove.pending} onClick={confirm}>
              {remove.pending ? t.fieldEdit.deleting : t.fieldEdit.deleteFieldConfirm}
            </button>
            <button type="button" className="link" onClick={() => setConfirming(false)}>
              {t.common.cancel}
            </button>
          </div>
          {remove.error && <p className="error-text" role="alert">{remove.error}</p>}
        </>
      ) : (
        <>
          <p className="muted">{t.fieldEdit.deleteFieldLead}</p>
          <button type="button" className="link danger-link" onClick={() => setConfirming(true)}>
            {t.fieldEdit.deleteField}
          </button>
        </>
      )}
    </section>
  )
}
