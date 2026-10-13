import type { ReactNode } from 'react'
import type { Load } from '../hooks/useLoad'

interface Props<T> {
  state: Load<T>
  loadingText: string
  errorTitle: string
  onRetry: () => void
  children: (data: T) => ReactNode
}

/** Yükleniyor / hata / hazır durumlarının ortak görünümü. */
export function Loadable<T>({ state, loadingText, errorTitle, onRetry, children }: Props<T>) {
  if (state.status === 'loading') {
    return (
      <div className="state" aria-busy="true">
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
          Tekrar dene
        </button>
      </div>
    )
  }
  return <>{children(state.data)}</>
}
