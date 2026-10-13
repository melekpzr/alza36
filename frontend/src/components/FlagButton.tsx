import { useState } from 'react'
import { api } from '../api'
import { useAsyncAction } from '../hooks/useAsyncAction'

const sendFlag = (questionId: string) => api.flag(questionId).then(() => true)

/** "Bu soruda hata var": soruyu incelemeye gönderir. */
export function FlagButton({ questionId }: { questionId: string }) {
  const [sent, setSent] = useState(false)
  const flag = useAsyncAction(sendFlag)

  async function send() {
    // run başarıda true, hatada undefined döner; state'teki error bu anda henüz güncel değildir.
    if (await flag.run(questionId)) setSent(true)
  }

  return (
    <button type="button" className="link" onClick={send} disabled={sent || flag.pending}
            title={flag.error ?? undefined}>
      {sent ? 'Bildirildi, inceleyeceğiz' : flag.error ? 'Bildirilemedi, tekrar dene' : 'Bu soruda hata var'}
    </button>
  )
}
