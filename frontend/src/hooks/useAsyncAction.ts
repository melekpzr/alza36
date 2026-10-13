import { useCallback, useState } from 'react'
import { messageOf } from '../api'

/**
 * Bir async işlemi bekleme ve hata durumuyla birlikte çalıştırır.
 * Hata fırlatmaz; hatayı kullanıcıya gösterilecek metin olarak `error`a koyar ve undefined döner.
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
