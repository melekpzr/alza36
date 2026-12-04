import type { AnswerResult } from '../api'
import { formatNextReview } from '../dates'
import { t } from '../i18n'

/** Right after answering: right or wrong, the short explanation, when the question comes back. */
export function AnswerFeedback({ result, today }: { result: AnswerResult; today: string }) {
  const when = formatNextReview(result.nextReview, today)
  return (
    <div className="explanation" aria-live="polite">
      <p className="verdict" data-correct={result.correct}>
        {result.correct ? t.question.correct : t.question.wrong}
      </p>
      <p>{result.explanation}</p>
      <p className="next-review">
        {result.correct ? t.question.nextReviewAfterCorrect(when) : t.question.nextReviewAfterWrong(when)}
      </p>
    </div>
  )
}
