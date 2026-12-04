import { useCallback, useState, type FormEvent } from 'react'
import { api, type Field, type TopicSubscription } from '../api'
import { LevelMeter } from '../components/LevelMeter'
import { Loadable } from '../components/Loadable'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'
import { t } from '../i18n'

interface Props {
  fieldId: string
  onSaved: (subscriptions: TopicSubscription[]) => void
}

/** Choosing which topics of one field the questions come from. Selections in other fields stay as they are. */
export function FieldTopicsScreen({ fieldId, onSaved }: Props) {
  const load = useCallback(
    () =>
      Promise.all([api.fields(), api.subscriptions()]).then(
        ([fields, subscriptions]) => [fields.find((f) => f.id === fieldId) ?? null, subscriptions] as const,
      ),
    [fieldId],
  )
  const { state, reload } = useLoad(load, t.errors.loadTopics)
  return (
    <Loadable state={state} loadingText={t.topics.loading} errorTitle={t.topics.failed} onRetry={reload}>
      {([field, subscriptions]) =>
        field ? (
          <TopicChecklist field={field} subscriptions={subscriptions} onSaved={onSaved} />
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

interface ChecklistProps {
  field: Field
  subscriptions: readonly TopicSubscription[]
  onSaved: (subscriptions: TopicSubscription[]) => void
}

function TopicChecklist({ field, subscriptions, onSaved }: ChecklistProps) {
  const byTopic = new Map(subscriptions.map((s) => [s.topicId, s]))
  const fieldTopics = new Set(field.topics.map((topic) => topic.id))
  const [initial] = useState(() => new Set(field.topics.filter((topic) => byTopic.has(topic.id)).map((topic) => topic.id)))
  const [selected, setSelected] = useState(() => new Set(initial))
  const save = useAsyncAction(api.saveSubscriptions)
  const changed = selected.size !== initial.size || [...selected].some((id) => !initial.has(id))

  function toggle(topicId: string) {
    setSelected((prev) => {
      const next = new Set(prev)
      if (next.has(topicId)) {
        next.delete(topicId)
      } else {
        next.add(topicId)
      }
      return next
    })
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    const others = subscriptions.map((s) => s.topicId).filter((id) => !fieldTopics.has(id))
    const saved = await save.run([...others, ...selected])
    if (saved) onSaved(saved)
  }

  return (
    <form className="screen" onSubmit={submit}>
      <div className="screen-head">
        <div className="title-row">
          <h2 className="screen-title">{t.fields.topicsTitle(field.name)}</h2>
          <a className="quiet-link" href={hrefOf({ name: 'fieldEdit', fieldId: field.id })}>
            {t.fieldEdit.edit}
          </a>
        </div>
        <p className="lead">{t.topics.lead}</p>
      </div>

      <div className="topics">
        {field.topics.map((topic) => {
          const subscription = byTopic.get(topic.id)
          return (
            <label key={topic.id} className="topic" data-checked={selected.has(topic.id)}>
              <input
                type="checkbox"
                id={`topic-${topic.id}`}
                checked={selected.has(topic.id)}
                onChange={() => toggle(topic.id)}
              />
              <span className="topic-name">{topic.name}</span>
              {subscription?.placed && <LevelMeter level={subscription.level} />}
              {subscription && !subscription.placed && <span className="muted">{t.topics.awaitingPlacement}</span>}
            </label>
          )
        })}
      </div>

      <div className="sticky-actions">
        <span className="muted">{selected.size === 0 ? t.fields.noneSelectedHint : t.topics.selected(selected.size)}</span>
        <button type="submit" className="primary" disabled={!changed || save.pending}>
          {save.pending ? t.common.saving : t.common.save}
        </button>
        {save.error && <p className="error-text" role="alert">{save.error}</p>}
      </div>
    </form>
  )
}
