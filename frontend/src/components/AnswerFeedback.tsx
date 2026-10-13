import type { AnswerResult } from '../api'
import { formatNextReview } from '../dates'

/** Cevaptan hemen sonra: doğru mu, kısa açıklama, soru ne zaman tekrar gelecek. */
export function AnswerFeedback({ result, today }: { result: AnswerResult; today: string }) {
  const when = formatNextReview(result.nextReview, today)
  return (
    <div className="explanation" aria-live="polite">
      <p className="verdict" data-correct={result.correct}>
        {result.correct ? 'Doğru.' : 'Bu sefer olmadı.'}
      </p>
      <p>{result.explanation}</p>
      <p className="next-review">
        {result.correct
          ? `Bu soruyu ${when} tekrar göreceksin. Bildikçe aralık açılacak.`
          : `Bu soru ${when} tekrar gelecek.`}
      </p>
    </div>
  )
}
