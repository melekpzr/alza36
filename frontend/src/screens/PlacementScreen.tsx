import { useState } from 'react'
import { api, type PlacementAnswer, type PlacementQuiz, type TopicLevel } from '../api'
import { LevelMeter } from '../components/LevelMeter'
import { Loadable } from '../components/Loadable'
import { OptionList } from '../components/OptionList'
import { ProgressStrip, type SegmentState } from '../components/ProgressStrip'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'

/** "Bilmiyorum" yanlış sayılır; tahminle tutturulan cevaplar seviyeyi yanlış gösterir. */
const DONT_KNOW = 'Bilmiyorum'
const SECONDS_PER_QUESTION = 25

/** Yeni seçilen konular için kısa seviye testi. */
export function PlacementScreen({ onDone }: { onDone: () => void }) {
  const { state, reload } = useLoad(api.placement, 'Seviye testi yüklenemedi.')
  return (
    <Loadable state={state} loadingText="Seviye testi hazırlanıyor…" errorTitle="Seviye testi yüklenemedi" onRetry={reload}>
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
        <ProgressStrip segments={segments} label={`${quiz.questions.length} sorudan ${step.index + 1}. soru`} />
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
  const minutes = Math.max(1, Math.ceil((props.questionCount * SECONDS_PER_QUESTION) / 60))
  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">Kısa bir seviye testi</h2>
        {props.questionCount > 0 ? (
          <p className="lead">
            {props.questionCount} soru, yaklaşık {minutes} dakika. Her konuda nereden başlayacağını bulacağız. Bilmediğin
            soruda tahmin etme, “{DONT_KNOW}” de; böylece seviyen daha doğru çıkar.
          </p>
        ) : (
          <p className="lead">
            Seçtiğin konularda henüz soru yok. Sorular hazırlanınca temel seviyeden başlayacaksın.
          </p>
        )}
      </div>
      <div className="actions">
        <button type="button" className="primary" disabled={props.pending} onClick={props.onStart}>
          {props.questionCount > 0 ? 'Teste başla' : 'Devam et'}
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
          {pending ? 'Değerlendiriliyor…' : isLast ? 'Testi bitir' : 'Sonraki'}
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
        <h2 className="screen-title">Başlangıç seviyelerin</h2>
        <p className="lead">
          {levels.length > 0
            ? 'Günlük yeni sorular bu seviyelere yakın zorlukta seçilecek. Testteki sorular da tekrar planına eklendi.'
            : 'Seviye testi bekleyen konu yok.'}
        </p>
      </div>
      {levels.length > 0 && (
        <ul className="results">
          {levels.map((l) => (
            <li key={l.topicId}>
              <span className="topic-name">{l.topicName}</span>
              <LevelMeter level={l.level} />
              {!l.assessed && (
                <span className="muted results-note">Bu konuda henüz soru yok; hazır olunca bu seviyeden başlayacaksın.</span>
              )}
            </li>
          ))}
        </ul>
      )}
      <div className="actions">
        <button type="button" className="primary" onClick={onDone}>
          Günün sorularına geç
        </button>
      </div>
    </div>
  )
}
