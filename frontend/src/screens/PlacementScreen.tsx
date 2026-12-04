import { useState } from 'react'
import { api, type PlacementAnswer, type PlacementQuiz, type TopicLevel } from '../api'
import { LevelMeter } from '../components/LevelMeter'
import { Loadable } from '../components/Loadable'
import { OptionList } from '../components/OptionList'
import { ProgressStrip, type SegmentState } from '../components/ProgressStrip'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'
import { t } from '../i18n'

/** "I don't know" counts as wrong; lucky guesses would make the level look higher than it is. */
const DONT_KNOW = t.placement.dontKnow
const SECONDS_PER_QUESTION = 25
const SECONDS_PER_MINUTE = 60
const MIN_MINUTES = 1

/** A short placement quiz for newly selected topics. */
export function PlacementScreen({ onDone }: { onDone: () => void }) {
  const { state, reload } = useLoad(api.placement, t.errors.loadPlacement)
  return (
    <Loadable state={state} loadingText={t.placement.loading} errorTitle={t.placement.failed} onRetry={reload}>
      {(quiz) => <PlacementRunner quiz={quiz} onDone={onDone} />}
    </Loadable>
  )
}

type Step = { kind: 'intro' } | { kind: 'asking'; index: number } | { kind: 'results'; levels: TopicLevel[] }

function PlacementRunner({ quiz, onDone }: { quiz: PlacementQuiz; onDone: () => void }) {
  const [step, setStep] = useState<Step>({ kind: 'intro' })
  const [answers, setAnswers] = useState<PlacementAnswer[]>([])
  const submit = useAsyncAction(api.submitPlacement)

  async function finish(all: PlacementAnswer[]) {
    const levels = await submit.run(all)
    if (levels) setStep({ kind: 'results', levels })
  }

  function answer(questionId: string, value: string) {
    const all = [...answers, { questionId, answer: value }]
    setAnswers(all)
    window.scrollTo({ top: 0 })
    if (all.length < quiz.questions.length) {
      setStep({ kind: 'asking', index: all.length })
    } else {
      void finish(all)
    }
  }

  if (step.kind === 'results') return <Results levels={step.levels} onDone={onDone} />

  if (step.kind === 'intro') {
    return (
      <Intro
        questionCount={quiz.questions.length}
        pending={submit.pending}
        error={submit.error}
        onStart={() => (quiz.questions.length > 0 ? setStep({ kind: 'asking', index: 0 }) : finish([]))}
      />
    )
  }

  const question = quiz.questions[step.index]
  const segments: SegmentState[] = quiz.questions.map((_, i) =>
    i < step.index ? 'done' : i === step.index ? 'current' : 'todo',
  )
  return (
    <div className="screen">
      <div className="screen-head">
        <ProgressStrip segments={segments} label={t.placement.progress(step.index + 1, quiz.questions.length)} />
      </div>
      <PlacementQuestion
        key={question.id}
        topicName={question.topicName}
        prompt={question.prompt}
        options={question.options}
        isLast={step.index === quiz.questions.length - 1}
        pending={submit.pending}
        error={submit.error}
        onAnswer={(value) => answer(question.id, value)}
      />
    </div>
  )
}

function Intro(props: { questionCount: number; pending: boolean; error: string | null; onStart: () => void }) {
  const minutes = Math.max(MIN_MINUTES, Math.ceil((props.questionCount * SECONDS_PER_QUESTION) / SECONDS_PER_MINUTE))
  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">{t.placement.title}</h2>
        <p className="lead">
          {props.questionCount > 0 ? t.placement.intro(props.questionCount, minutes, DONT_KNOW) : t.placement.noQuestions}
        </p>
      </div>
      <div className="actions">
        <button type="button" className="primary" disabled={props.pending} onClick={props.onStart}>
          {props.questionCount > 0 ? t.placement.start : t.common.continue}
        </button>
      </div>
      {props.error && <p className="error-text" role="alert">{props.error}</p>}
    </div>
  )
}

interface QuestionProps {
  topicName: string
  prompt: string
  options: string[]
  isLast: boolean
  pending: boolean
  error: string | null
  onAnswer: (value: string) => void
}

function PlacementQuestion({ topicName, prompt, options, isLast, pending, error, onAnswer }: QuestionProps) {
  const [selected, setSelected] = useState<string | null>(null)
  return (
    <section className="question" aria-labelledby="placement-prompt">
      <p className="question-meta">{topicName}</p>
      <h2 className="prompt" id="placement-prompt">
        {prompt}
      </h2>
      <OptionList
        labelledBy="placement-prompt"
        options={options}
        selected={selected}
        result={null}
        disabled={pending}
        onSelect={setSelected}
      />
      {error && <p className="error-text" role="alert">{error}</p>}
      <div className="actions">
        <button type="button" className="primary" disabled={!selected || pending} onClick={() => selected && onAnswer(selected)}>
          {pending ? t.placement.grading : isLast ? t.placement.finish : t.placement.next}
        </button>
        <button type="button" className="link" disabled={pending} onClick={() => onAnswer(DONT_KNOW)}>
          {DONT_KNOW}
        </button>
      </div>
    </section>
  )
}

function Results({ levels, onDone }: { levels: TopicLevel[]; onDone: () => void }) {
  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">{t.placement.resultsTitle}</h2>
        <p className="lead">{levels.length > 0 ? t.placement.resultsLead : t.placement.nothingPending}</p>
      </div>
      {levels.length > 0 && (
        <ul className="results">
          {levels.map((l) => (
            <li key={l.topicId}>
              <span className="topic-name">{l.topicName}</span>
              <LevelMeter level={l.level} />
              {!l.assessed && (
                <span className="muted results-note">{t.placement.noQuestionsYet}</span>
              )}
            </li>
          ))}
        </ul>
      )}
      <div className="actions">
        <button type="button" className="primary" onClick={onDone}>
          {t.placement.toToday}
        </button>
      </div>
    </div>
  )
}
