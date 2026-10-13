import { useCallback, useEffect, useState } from 'react'
import { api, type AnswerResult, type DailySet } from './api'
import { formatDayHeading } from './dates'
import { ProgressStrip } from './components/ProgressStrip'
import { QuestionCard } from './components/QuestionCard'
import { Summary } from './components/Summary'

type Load =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; set: DailySet }

export function App() {
  const [load, setLoad] = useState<Load>({ status: 'loading' })
  // Gösterilen soru. Cevaplandıktan sonra kullanıcı "Sonraki soru"ya basana kadar yerinde kalır.
  const [index, setIndex] = useState(0)

  const fetchSet = useCallback(async () => {
    setLoad({ status: 'loading' })
    try {
      const set = await api.dailySet()
      const firstOpen = set.questions.findIndex((q) => !q.answered)
      setIndex(firstOpen === -1 ? set.questions.length : firstOpen)
      setLoad({ status: 'ready', set })
    } catch (e) {
      setLoad({ status: 'error', message: e instanceof Error ? e.message : 'Sorular yüklenemedi.' })
    }
  }, [])

  useEffect(() => {
    void fetchSet()
  }, [fetchSet])

  function recordAnswer(questionId: string, result: AnswerResult & { givenAnswer: string }) {
    setLoad((prev) => {
      if (prev.status !== 'ready') return prev
      const questions = prev.set.questions.map((q) => (q.id === questionId ? { ...q, answered: result } : q))
      return { status: 'ready', set: { ...prev.set, questions, completed: questions.every((q) => q.answered) } }
    })
  }

  return (
    <main className="app">
      <header className="top">
        <div className="top-row">
          <h1 className="wordmark">Hatırla</h1>
          {load.status === 'ready' && <span className="day">{formatDayHeading(load.set.date)}</span>}
        </div>
        {api.demo && (
          <p className="demo-note">
            Bu bir deneme sürümü: sorular örnek, cevapların sadece bu sayfa açıkken tutulur.
          </p>
        )}
        {load.status === 'ready' && load.set.questions.length > 0 && (
          <ProgressStrip
            questions={load.set.questions}
            currentIndex={index < load.set.questions.length ? index : null}
          />
        )}
      </header>

      {load.status === 'loading' && (
        <div className="state" aria-busy="true">
          <p>Günün soruları hazırlanıyor…</p>
        </div>
      )}

      {load.status === 'error' && (
        <div className="state" role="alert">
          <h2>Sorular yüklenemedi</h2>
          <p>{load.message}</p>
          <button type="button" className="primary" onClick={fetchSet}>
            Tekrar dene
          </button>
        </div>
      )}

      {load.status === 'ready' && load.set.questions.length === 0 && (
        <div className="state">
          <h2>Bugün için soru yok</h2>
          <p>
            Seçtiğin konularda sorular hazırlanıyor. Biraz sonra tekrar bak; hazır olduğunda sabah bildirimiyle
            haber vereceğiz.
          </p>
        </div>
      )}

      {load.status === 'ready' && load.set.questions.length > 0 && (
        index < load.set.questions.length ? (
          <QuestionCard
            key={load.set.questions[index].id}
            question={load.set.questions[index]}
            index={index}
            total={load.set.questions.length}
            today={load.set.date}
            isLast={index === load.set.questions.length - 1}
            onAnswered={(r) => recordAnswer(load.set.questions[index].id, r)}
            onNext={() => {
              const next = load.set.questions.findIndex((q, i) => i > index && !q.answered)
              setIndex(next === -1 ? load.set.questions.length : next)
              window.scrollTo({ top: 0 })
            }}
          />
        ) : (
          <Summary questions={load.set.questions} today={load.set.date} />
        )
      )}
    </main>
  )
}
