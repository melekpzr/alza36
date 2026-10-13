import { api, type MyField } from '../api'
import { Loadable } from '../components/Loadable'
import { ProgressStrip, type SegmentState } from '../components/ProgressStrip'
import { formatDayHeading } from '../dates'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'
import { hhmm, localIsoDate } from '../time'

function todayStatus(today: MyField['today']): string {
  if (!today) return 'Bugün henüz başlamadın'
  if (today.answered === today.total) return 'Bugün tamamlandı'
  return `${today.answered} / ${today.total} soru`
}

function segmentsOf(today: NonNullable<MyField['today']>): SegmentState[] {
  return Array.from({ length: today.total }, (_, i) => (i < today.answered ? 'done' : 'todo'))
}

/** Ana ekran: kullanıcının alanları, bugünkü ilerleme ve bildirim saatleri. */
export function HomeScreen({ pendingPlacement }: { pendingPlacement: number }) {
  const { state, reload } = useLoad(api.myFields, 'Alanların yüklenemedi.')
  return (
    <div className="screen">
      <div className="screen-head">
        <p className="day">{formatDayHeading(localIsoDate())}</p>
        <h2 className="screen-title">Alanların</h2>
        {pendingPlacement > 0 && (
          <p className="notice">
            {pendingPlacement} konu seviye testi bekliyor. <a href={hrefOf({ name: 'placement' })}>Teste başla</a>
          </p>
        )}
      </div>

      <Loadable state={state} loadingText="Alanların yükleniyor…" errorTitle="Alanların yüklenemedi" onRetry={reload}>
        {(fields) => (
          <ul className="field-cards">
            {fields.map((f) => (
              <li key={f.fieldId} className="field-card">
                <a className="field-card-main" href={hrefOf({ name: 'field', fieldId: f.fieldId })}>
                  <span className="field-card-name">{f.name}</span>
                  <span className="field-card-status">{todayStatus(f.today)}</span>
                </a>
                {f.today && (
                  <ProgressStrip segments={segmentsOf(f.today)} label={todayStatus(f.today)} />
                )}
                <div className="field-card-meta">
                  <span className="muted">
                    {f.settings.notificationsEnabled ? `Bildirim her gün ${hhmm(f.settings.notifyAt)}` : 'Bildirim kapalı'}
                  </span>
                  <a className="quiet-link" href={hrefOf({ name: 'fieldSettings', fieldId: f.fieldId })}>
                    Ayarlar
                  </a>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loadable>

      <div className="actions">
        <a className="secondary" href={hrefOf({ name: 'newField' })}>
          Alan ekle
        </a>
        <a className="quiet-link" href={hrefOf({ name: 'topics' })}>
          Konuları düzenle
        </a>
      </div>
    </div>
  )
}
