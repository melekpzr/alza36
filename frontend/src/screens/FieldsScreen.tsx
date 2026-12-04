import { useState } from 'react'
import { api, type Field, type TopicSubscription } from '../api'
import { Loadable } from '../components/Loadable'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'
import { matchesAll, queryWords } from '../search'
import { t } from '../i18n'

/** With fewer fields than this, all cards fit on a screen and the search box would only be in the way. */
const SEARCH_FROM = 5

const loadFields = () => Promise.all([api.fields(), api.subscriptions()])

/** The fields tab: one card per field with its selection, links to its topics, settings and editing. */
export function FieldsScreen({ onboarding }: { onboarding: boolean }) {
  const { state, reload } = useLoad(loadFields, t.errors.loadTopics)
  return (
    <Loadable state={state} loadingText={t.fields.loading} errorTitle={t.fields.failed} onRetry={reload}>
      {([fields, subscriptions]) =>
        fields.length === 0 ? (
          <NoFieldsYet />
        ) : (
          <FieldList fields={fields} subscriptions={subscriptions} onboarding={onboarding} />
        )
      }
    </Loadable>
  )
}

/** A new user: no field comes ready-made; they create the first one. */
function NoFieldsYet() {
  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">{t.topics.onboardingTitle}</h2>
        <p className="lead">{t.topics.noFieldsLead}</p>
      </div>
      <div className="actions">
        <a className="primary" href={hrefOf({ name: 'newField' })}>
          {t.topics.addFirstField}
        </a>
      </div>
    </div>
  )
}

interface Match {
  field: Field
  /** Topics that matched the search when the field name alone did not; empty without a search. */
  topics: Field['topics']
}

/** Cards matching the search: by field name, or by topic (together with the field name: "kubernetes pod"). */
function matching(fields: Field[], query: string): Match[] {
  const words = queryWords(query)
  if (words.length === 0) return fields.map((field) => ({ field, topics: [] }))
  return fields.flatMap((field) => {
    if (matchesAll(words, field.name)) return [{ field, topics: [] }]
    const topics = field.topics.filter((topic) => matchesAll(words, field.name, topic.name))
    return topics.length > 0 ? [{ field, topics }] : []
  })
}

interface ListProps {
  fields: Field[]
  subscriptions: TopicSubscription[]
  onboarding: boolean
}

function FieldList({ fields, subscriptions, onboarding }: ListProps) {
  const [query, setQuery] = useState('')
  const byTopic = new Map(subscriptions.map((s) => [s.topicId, s]))
  const shown = matching(fields, query)
  const searchable = fields.length >= SEARCH_FROM

  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">{onboarding ? t.topics.onboardingTitle : t.fields.title}</h2>
        <p className="lead">{onboarding ? t.fields.onboardingLead : t.fields.lead}</p>
        <div className="actions">
          <a className="primary" href={hrefOf({ name: 'newField' })}>
            {t.fields.addField}
          </a>
        </div>
        {searchable && (
          <>
            <label className="sr-only" htmlFor="field-search">
              {t.topics.search}
            </label>
            <input
              id="field-search"
              type="search"
              enterKeyHint="search"
              className="text-input"
              placeholder={t.topics.search}
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') e.currentTarget.blur()
              }}
            />
          </>
        )}
      </div>

      {shown.length === 0 && (
        <p className="notice">
          {t.topics.noMatch(query.trim())}{' '}
          <a href={hrefOf({ name: 'newField', request: query.trim() })}>{t.topics.addThisField}</a>
        </p>
      )}

      <ul className="field-cards">
        {shown.map(({ field, topics }) => {
          const selected = field.topics.filter((topic) => byTopic.has(topic.id))
          const awaiting = selected.filter((topic) => !byTopic.get(topic.id)?.placed).length
          return (
            <li key={field.id} className="field-card">
              <a className="field-card-main" href={hrefOf({ name: 'fieldTopics', fieldId: field.id })}>
                <span className="field-card-name">{field.name}</span>
                <span className="field-card-status">
                  {selected.length === 0
                    ? t.fields.noneSelected
                    : t.fields.selected(selected.length, field.topics.length)}
                </span>
              </a>
              {topics.length > 0 && (
                <p className="muted field-card-matches">
                  {t.fields.matchingTopics(topics.map((topic) => topic.name).join(t.fields.listSeparator))}
                </p>
              )}
              {awaiting > 0 && <p className="muted">{t.fields.awaitingPlacement(awaiting)}</p>}
              <div className="field-card-meta">
                <a className="quiet-link" href={hrefOf({ name: 'fieldTopics', fieldId: field.id })}>
                  {t.fields.chooseTopics}
                </a>
                <span className="field-card-links">
                  {selected.length > 0 && (
                    <a className="quiet-link" href={hrefOf({ name: 'fieldSettings', fieldId: field.id })}>
                      {t.common.settings}
                    </a>
                  )}
                  <a className="quiet-link" href={hrefOf({ name: 'fieldEdit', fieldId: field.id })}>
                    {t.fieldEdit.edit}
                  </a>
                </span>
              </div>
            </li>
          )
        })}
      </ul>
    </div>
  )
}
