import { useCallback, useEffect, useState } from 'react'
import { messageOf } from '../api'

export type Load<T> =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; data: T }

/**
 * Loads data when the screen opens. `update` changes the loaded data in place
 * (e.g. when an answer arrives), `reload` loads from scratch (showing the loading state),
 * `refresh` refreshes in the background without changing the screen.
 *
 * `load` must be the same function on every render (defined at module level or an api method);
 * otherwise every render triggers a reload.
 */
export function useLoad<T>(load: () => Promise<T>, failureMessage: string) {
  const [state, setState] = useState<Load<T>>({ status: 'loading' })

  const reload = useCallback(async () => {
    setState({ status: 'loading' })
    try {
      setState({ status: 'ready', data: await load() })
    } catch (e) {
      setState({ status: 'error', message: messageOf(e, failureMessage) })
    }
  }, [load, failureMessage])

  useEffect(() => {
    void reload()
  }, [reload])

  const refresh = useCallback(async () => {
    try {
      const data = await load()
      setState({ status: 'ready', data })
    } catch {
      // If a background refresh fails, the current data stays
    }
  }, [load])

  const update = useCallback((change: (data: T) => T) => {
    setState((prev) => (prev.status === 'ready' ? { status: 'ready', data: change(prev.data) } : prev))
  }, [])

  return { state, reload, refresh, update }
}
