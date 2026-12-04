import { usePush } from '../push'
import { t } from '../i18n'

/** On the home screen: explains how to turn morning notifications on for this device. Hidden when they are on. */
export function NotificationPrompt() {
  const push = usePush()

  switch (push.state) {
    case 'off':
      return (
        <div className="notice push-prompt">
          <p>{t.push.prompt}</p>
          <button type="button" className="primary" onClick={push.turnOn} disabled={push.pending}>
            {push.pending ? t.push.turningOn : t.push.turnOn}
          </button>
          {push.error && <p className="error-text" role="alert">{push.error}</p>}
        </div>
      )
    case 'denied':
      return (
        <p className="notice">{t.push.denied(t.app.name)}</p>
      )
    case 'needsInstall':
      return (
        <p className="notice">{t.push.needsInstall(t.app.name)}</p>
      )
    case 'unavailable':
      return import.meta.env.DEV ? (
        <p className="muted">{t.push.unavailableInDev}</p>
      ) : null
    default:
      return null
  }
}
