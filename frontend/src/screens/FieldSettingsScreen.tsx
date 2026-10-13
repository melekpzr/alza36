import { useState, type FormEvent } from 'react'
import { api, type FieldSettings, type MyField } from '../api'
import { Loadable } from '../components/Loadable'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'
import { navigate } from '../hooks/useRoute'
import { hhmm } from '../time'

const SIZE_CHOICES = [3, 5, 10]

interface Props {
  fieldId: string
  onSubscriptionsChanged: () => void
}

/** Bir alanın ayarları: bildirim açık/kapalı, saati, günlük soru sayısı; alandan çıkma. */
export function FieldSettingsScreen({ fieldId, onSubscriptionsChanged }: Props) {
  const { state, reload } = useLoad(api.myFields, 'Ayarlar yüklenemedi.')
  return (
    <Loadable state={state} loadingText="Ayarlar yükleniyor…" errorTitle="Ayarlar yüklenemedi" onRetry={reload}>
      {(fields) => {
        const field = fields.find((f) => f.fieldId === fieldId)
        return field ? (
          <SettingsForm field={field} onSubscriptionsChanged={onSubscriptionsChanged} />
        ) : (
          <div className="state">
            <h2>Bu alan seçili değil</h2>
            <p>Alanı Konular ekranından seçebilirsin.</p>
          </div>
        )
      }}
    </Loadable>
  )
}

/** Alanın tüm konularını seçimden çıkarır; diğer alanlardaki seçimlere dokunmaz. */
async function leaveField(fieldId: string) {
  const [fields, subscriptions] = await Promise.all([api.fields(), api.subscriptions()])
  const fieldTopics = new Set(fields.find((f) => f.id === fieldId)?.topics.map((t) => t.id) ?? [])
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
          <p className="lead">Bu alanın soruları kendi bildirimiyle, kendi saatinde gelir.</p>
        </div>

        <div className="setting">
          <label className="switch" htmlFor="notifications-enabled">
            <input
              id="notifications-enabled"
              type="checkbox"
              checked={settings.notificationsEnabled}
              onChange={(e) => set('notificationsEnabled', e.target.checked)}
            />
            <span>Her gün bildirim gönder</span>
          </label>
          <label className="setting-row" htmlFor="notify-at">
            <span>Bildirim saati</span>
            <input
              id="notify-at"
              type="time"
              required
              value={settings.notifyAt}
              disabled={!settings.notificationsEnabled}
              onChange={(e) => set('notifyAt', e.target.value)}
            />
          </label>
        </div>

        <fieldset className="setting">
          <legend>Günde kaç soru?</legend>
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
          <p className="muted">Değişiklik yarının setinden itibaren geçerli olur.</p>
        </fieldset>

        <div className="actions">
          <button type="submit" className="primary" disabled={save.pending}>
            {save.pending ? 'Kaydediliyor…' : 'Kaydet'}
          </button>
        </div>
        {save.error && <p className="error-text" role="alert">{save.error}</p>}
      </form>

      <div className="leave">
        {confirmingLeave ? (
          <>
            <p>Bu alanın soruları artık gelmez. İlerlemen silinmez; alanı istediğin zaman geri ekleyebilirsin.</p>
            <div className="actions">
              <button type="button" className="secondary danger" disabled={leave.pending} onClick={confirmLeave}>
                {leave.pending ? 'Çıkılıyor…' : 'Alandan çık'}
              </button>
              <button type="button" className="link" onClick={() => setConfirmingLeave(false)}>
                Vazgeç
              </button>
            </div>
            {leave.error && <p className="error-text" role="alert">{leave.error}</p>}
          </>
        ) : (
          <button type="button" className="link" onClick={() => setConfirmingLeave(true)}>
            Bu alandan çık
          </button>
        )}
      </div>
    </div>
  )
}
