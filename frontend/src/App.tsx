import { api, type TopicSubscription } from './api'
import { Loadable } from './components/Loadable'
import { useLoad } from './hooks/useLoad'
import { navigate, useRoute, type Route } from './hooks/useRoute'
import { PlacementScreen } from './screens/PlacementScreen'
import { TodayScreen } from './screens/TodayScreen'
import { TopicsScreen } from './screens/TopicsScreen'

/**
 * Hangi ekranın gösterileceğine karar verir. Henüz konu seçilmemişse adres ne olursa olsun
 * konu seçimi gösterilir (ilk açılış).
 */
export function App() {
  const route = useRoute()
  const subscriptions = useLoad(api.subscriptions, 'Konuların yüklenemedi.')
  const onboarding = subscriptions.state.status === 'ready' && subscriptions.state.data.length === 0

  function afterTopicsSaved(saved: TopicSubscription[]) {
    subscriptions.update(() => saved)
    navigate(saved.some((s) => !s.placed) ? 'placement' : 'today')
  }

  function afterPlacement() {
    void subscriptions.reload()
    navigate('today')
  }

  return (
    <main className="app">
      <header className="top">
        <div className="top-row">
          <h1 className="wordmark">Hatırla</h1>
          {!onboarding && subscriptions.state.status === 'ready' && <Nav route={route} />}
        </div>
        {api.demo && (
          <p className="demo-note">Bu bir deneme sürümü: sorular örnek, yaptıkların sadece bu sayfa açıkken tutulur.</p>
        )}
      </header>

      <Loadable
        state={subscriptions.state}
        loadingText="Yükleniyor…"
        errorTitle="Konuların yüklenemedi"
        onRetry={subscriptions.reload}
      >
        {(subs) => {
          if (subs.length === 0 || route === 'topics') {
            return <TopicsScreen onboarding={subs.length === 0} onSaved={afterTopicsSaved} />
          }
          if (route === 'placement') {
            return <PlacementScreen onDone={afterPlacement} />
          }
          return <TodayScreen pendingPlacement={subs.filter((s) => !s.placed).length} />
        }}
      </Loadable>
    </main>
  )
}

function Nav({ route }: { route: Route }) {
  return (
    <nav className="nav" aria-label="Ekranlar">
      {route === 'today' ? <a href="#/konular">Konular</a> : <a href="#" onClick={(e) => { e.preventDefault(); navigate('today') }}>Bugünün soruları</a>}
    </nav>
  )
}
