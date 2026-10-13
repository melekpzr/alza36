import { useCallback, useEffect, useState } from 'react'
import { messageOf } from '../api'

export type Load<T> =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; data: T }

/**
 * Ekran açılınca veriyi yükler. `update` ile yüklenmiş veri yerinde değiştirilebilir
 * (ör. cevap gelince), `reload` ile baştan yüklenir.
 *
 * `load` her render'da aynı fonksiyon olmalı (modül düzeyinde tanımlı ya da api metodu);
 * yoksa her render yeniden yükleme tetikler.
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

  const update = useCallback((change: (data: T) => T) => {
    setState((prev) => (prev.status === 'ready' ? { status: 'ready', data: change(prev.data) } : prev))
  }, [])

  return { state, reload, update }
}
