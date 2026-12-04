import { useState } from 'react'
import { api } from '../api'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { t } from '../i18n'

const sendFlag = (questionId: string) => api.flag(questionId).then(() => true)

/** "This question is wrong": sends the question for review. */
export function FlagButton({ questionId }: { questionId: string }) {
  const [sent, setSent] = useState(false)
  const flag = useAsyncAction(sendFlag)

  async function send() {
    // run returns true on success and undefined on error; the error in state is not updated yet at this point.
    if (await flag.run(questionId)) setSent(true)
  }

  return (
    <button type="button" className="link" onClick={send} disabled={sent || flag.pending}
            title={flag.error ?? undefined}>
      {sent ? t.question.flagged : flag.error ? t.question.flagFailed : t.question.flag}
    </button>
  )
}
