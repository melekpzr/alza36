import { useCallback, useState } from 'react'
import { messageOf } from '../api'

/**
 * Runs an async action with pending and error state.
 * Never throws; puts the error as user-facing text into `error` and returns undefined.
 */
export function useAsyncAction<Args extends unknown[], Result>(action: (...args: Args) => Promise<Result>) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const run = useCallback(
    async (...args: Args): Promise<Result | undefined> => {
      setPending(true)
      setError(null)
      try {
        return await action(...args)
      } catch (e) {
        setError(messageOf(e))
        return undefined
      } finally {
        setPending(false)
      }
    },
    [action],
  )

  return { run, pending, error }
}
