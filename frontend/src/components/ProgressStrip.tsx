export type SegmentState = 'right' | 'wrong' | 'done' | 'current' | 'todo'

interface Props {
  segments: SegmentState[]
  /** Summary for screen readers, e.g. "2 of 5 questions answered" */
  label: string
}

/** Each segment is a question: right, wrong, answered (result hidden), current or upcoming. */
export function ProgressStrip({ segments, label }: Props) {
  return (
    <ol className="progress" aria-label={label}>
      {segments.map((state, i) => (
        <li key={i} data-state={state} />
      ))}
    </ol>
  )
}
