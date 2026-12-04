import type { ReactNode } from 'react'
import type { Load } from '../hooks/useLoad'
import { Fish } from './Fish'
import { t } from '../i18n'

interface Props<T> {
  state: Load<T>
  loadingText: string
  errorTitle: string
  onRetry: () => void
  children: (data: T) => ReactNode
}

/** Shared view of the loading / error / ready states. */
export function Loadable<T>({ state, loadingText, errorTitle, onRetry, children }: Props<T>) {
  if (state.status === 'loading') {
    return (
      <div className="state waiting-state" aria-busy="true">
        <Fish className="state-fish waiting-fish" />
        <p>{loadingText}</p>
      </div>
    )
  }
  if (state.status === 'error') {
    return (
      <div className="state" role="alert">
        <h2>{errorTitle}</h2>
        <p>{state.message}</p>
        <button type="button" className="primary" onClick={onRetry}>
          {t.common.retry}
        </button>
      </div>
    )
  }
  return <>{children(state.data)}</>
}
