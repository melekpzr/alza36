import { useState, type FormEvent } from 'react'
import { api, type Field, type TopicSubscription } from '../api'
import { LevelMeter } from '../components/LevelMeter'
import { Loadable } from '../components/Loadable'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'

interface Props {
  /** İlk açılış: henüz hiç konu seçilmemiş. */
  onboarding: boolean
  onSaved: (subscriptions: TopicSubscription[]) => void
}

const loadTopics = () => Promise.all([api.fields(), api.subscriptions()])

/** Alanlar ve konular: hangi konulardan soru geleceğini seç. */
export function TopicsScreen({ onboarding, onSaved }: Props) {
  const { state, reload } = useLoad(loadTopics, 'Konular yüklenemedi.')
  return (
    <Loadable state={state} loadingText="Konular yükleniyor…" errorTitle="Konular yüklenemedi" onRetry={reload}>
      {([fields, subscriptions]) => (
        <TopicPicker fields={fields} subscriptions={subscriptions} onboarding={onboarding} onSaved={onSaved} />
      )}
    </Loadable>
  )
}

interface PickerProps extends Props {
  fields: Field[]
  subscriptions: TopicSubscription[]
}

function TopicPicker({ fields, subscriptions, onboarding, onSaved }: PickerProps) {
  const [selected, setSelected] = useState(() => new Set(subscriptions.map((s) => s.topicId)))
  const save = useAsyncAction(api.saveSubscriptions)
  const byTopic = new Map(subscriptions.map((s) => [s.topicId, s]))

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
    const saved = await save.run([...selected])
    if (saved) onSaved(saved)
  }

  return (
    <form className="screen" onSubmit={submit}>
      <div className="screen-head">
        <h2 className="screen-title">{onboarding ? 'Neleri hatırlamak istiyorsun?' : 'Konular'}</h2>
        <p className="lead">
          Seçtiğin konulardan her sabah birkaç soru gelir. Yeni seçtiğin konular için kısa bir seviye testi yaparız.
        </p>
      </div>

      {fields.map((field) => (
        <fieldset key={field.id} className="field">
          <legend>{field.name}</legend>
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
                  {subscription && !subscription.placed && <span className="muted">Seviye testi bekliyor</span>}
                </label>
              )
            })}
          </div>
        </fieldset>
      ))}

      <div className="sticky-actions">
        <span className="muted">{selected.size === 0 ? 'Henüz konu seçmedin' : `${selected.size} konu seçili`}</span>
        <button type="submit" className="primary" disabled={selected.size === 0 || save.pending}>
          {save.pending ? 'Kaydediliyor…' : onboarding ? 'Devam et' : 'Kaydet'}
        </button>
        {save.error && <p className="error-text" role="alert">{save.error}</p>}
      </div>
    </form>
  )
}
