import { useState, type FormEvent } from 'react'
import { api, type FieldSettings, type MyField } from '../api'
import { Loadable } from '../components/Loadable'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'
import { hrefOf, navigate } from '../hooks/useRoute'
import { hhmm } from '../time'
import { t } from '../i18n'

const SIZE_CHOICES = [3, 5, 10]
/** The backend sends notifications every 5 minutes (alza36.notification.interval-minutes); times are picked in these steps. */
const NOTIFY_STEP_SECONDS = 5 * 60

interface Props {
  fieldId: string
  onSubscriptionsChanged: () => void
}

/** A field's settings: notifications on/off, their time, questions per day; leaving the field. */
export function FieldSettingsScreen({ fieldId, onSubscriptionsChanged }: Props) {
  const { state, reload } = useLoad(api.myFields, t.errors.loadSettings)
  return (
    <Loadable state={state} loadingText={t.fieldSettings.loading} errorTitle={t.fieldSettings.failed} onRetry={reload}>
      {(fields) => {
        const field = fields.find((f) => f.fieldId === fieldId)
        return field ? (
          <SettingsForm field={field} onSubscriptionsChanged={onSubscriptionsChanged} />
        ) : (
          <div className="state">
            <h2>{t.fieldSettings.notSelectedTitle}</h2>
            <p>{t.fieldSettings.notSelected}</p>
          </div>
        )
      }}
    </Loadable>
  )
}

/** Removes all of the field's topics from the selection; selections in other fields stay. */
async function leaveField(fieldId: string) {
  const [fields, subscriptions] = await Promise.all([api.fields(), api.subscriptions()])
  const fieldTopics = new Set(fields.find((f) => f.id === fieldId)?.topics.map((topic) => topic.id) ?? [])
  return api.saveSubscriptions(subscriptions.map((s) => s.topicId).filter((id) => !fieldTopics.has(id)))
}

function SettingsForm({ field, onSubscriptionsChanged }: { field: MyField; onSubscriptionsChanged: () => void }) {
  const [settings, setSettings] = useState<FieldSettings>({ ...field.settings, notifyAt: hhmm(field.settings.notifyAt) })
  const [confirmingLeave, setConfirmingLeave] = useState(false)
  const save = useAsyncAction(api.updateFieldSettings)
  const leave = useAsyncAction(leaveField)
  const sizes = [...new Set([...SIZE_CHOICES, field.settings.dailySize])].sort((a, b) => a - b)

  const set = <K extends keyof FieldSettings>(key: K, value: FieldSettings[K]) =>
    setSettings((prev) => ({ ...prev, [key]: value }))

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (await save.run(field.fieldId, settings)) navigate({ name: 'home' })
  }

  async function confirmLeave() {
    if (await leave.run(field.fieldId)) {
      onSubscriptionsChanged()
      navigate({ name: 'home' })
    }
  }

  return (
    <div className="screen">
      <form className="screen" onSubmit={submit}>
        <div className="screen-head">
          <h2 className="screen-title">{field.name}</h2>
          <p className="lead">{t.fieldSettings.lead}</p>
        </div>

        <div className="setting">
          <label className="switch" htmlFor="notifications-enabled">
            <input
              id="notifications-enabled"
              type="checkbox"
              checked={settings.notificationsEnabled}
              onChange={(e) => set('notificationsEnabled', e.target.checked)}
            />
            <span>{t.fieldSettings.notifyDaily}</span>
          </label>
          <label className="setting-row" htmlFor="notify-at">
            <span>{t.fieldSettings.notifyAt}</span>
            <input
              id="notify-at"
              type="time"
              step={NOTIFY_STEP_SECONDS}
              required
              value={settings.notifyAt}
              disabled={!settings.notificationsEnabled}
              onChange={(e) => set('notifyAt', e.target.value)}
            />
          </label>
        </div>

        <fieldset className="setting">
          <legend>{t.fieldSettings.dailySize}</legend>
          <div className="segmented">
            {sizes.map((size) => (
              <label key={size} data-checked={settings.dailySize === size}>
                <input
                  type="radio"
                  name="daily-size"
                  id={`daily-size-${size}`}
                  checked={settings.dailySize === size}
                  onChange={() => set('dailySize', size)}
                />
                {size}
              </label>
            ))}
          </div>
          <p className="muted">{t.fieldSettings.appliesTomorrow}</p>
        </fieldset>

        <div className="actions">
          <button type="submit" className="primary" disabled={save.pending}>
            {save.pending ? t.common.saving : t.common.save}
          </button>
        </div>
        {save.error && <p className="error-text" role="alert">{save.error}</p>}
      </form>

      <a className="quiet-link" href={hrefOf({ name: 'fieldEdit', fieldId: field.fieldId })}>
        {t.fieldEdit.editField}
      </a>

      <div className="leave">
        {confirmingLeave ? (
          <>
            <p>{t.fieldSettings.leaveWarning}</p>
            <div className="actions">
              <button type="button" className="secondary danger" disabled={leave.pending} onClick={confirmLeave}>
                {leave.pending ? t.fieldSettings.leaving : t.fieldSettings.leave}
              </button>
              <button type="button" className="link" onClick={() => setConfirmingLeave(false)}>
                {t.common.cancel}
              </button>
            </div>
            {leave.error && <p className="error-text" role="alert">{leave.error}</p>}
          </>
        ) : (
          <button type="button" className="link" onClick={() => setConfirmingLeave(true)}>
            {t.fieldSettings.leaveThisField}
          </button>
        )}
      </div>
    </div>
  )
}
