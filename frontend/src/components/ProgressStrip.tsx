export type SegmentState = 'right' | 'wrong' | 'done' | 'current' | 'todo'

interface Props {
  segments: SegmentState[]
  /** Ekran okuyucu için özet, ör. "5 sorudan 2 tanesi cevaplandı" */
  label: string
}

/** Her parça bir soru: doğru, yanlış, cevaplandı (sonuç gizli), şimdiki ya da sırada. */
export function ProgressStrip({ segments, label }: Props) {
  return (
    <ol className="progress" aria-label={label}>
      {segments.map((state, i) => (
        <li key={i} data-state={state} />
      ))}
    </ol>
  )
}
