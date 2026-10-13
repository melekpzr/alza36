import { api, type TopicSubscription } from './api'
import { Loadable } from './components/Loadable'
import { useLoad } from './hooks/useLoad'
import { hrefOf, navigate, useRoute, type Route } from './hooks/useRoute'
import { FieldScreen } from './screens/FieldScreen'
import { FieldSettingsScreen } from './screens/FieldSettingsScreen'
import { HomeScreen } from './screens/HomeScreen'
import { NewFieldScreen } from './screens/NewFieldScreen'
import { PlacementScreen } from './screens/PlacementScreen'
import { TopicsScreen } from './screens/TopicsScreen'

/**
 * Hangi ekranın gösterileceğine karar verir. Henüz konu seçilmemişse (ilk açılış) konu
 * seçimi ya da alan ekleme gösterilir; diğer adresler konu seçildikten sonra açılır.
 */
export function App() {
  const route = useRoute()
  const subscriptions = useLoad(api.subscriptions, 'Konuların yüklenemedi.')
  const ready = subscriptions.state.status === 'ready'
  const onboarding = subscriptions.state.status === 'ready' && subscriptions.state.data.length === 0

  function afterTopicsSaved(saved: TopicSubscription[]) {
    subscriptions.update(() => saved)
    navigate({ name: saved.some((s) => !s.placed) ? 'placement' : 'home' })
  }

  function afterPlacement() {
    void subscriptions.refresh()
    navigate({ name: 'home' })
  }

  const refreshSubscriptions = () => void subscriptions.refresh()

  return (
    <main className="app">
      <header className="top">
        <div className="top-row">
          <h1 className="wordmark">
            <a href={hrefOf({ name: 'home' })}>Hatırla</a>
          </h1>
          {ready && !onboarding && <Nav route={route} />}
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
          if (route.name === 'newField') {
            return <NewFieldScreen onSubscriptionsChanged={refreshSubscriptions} />
          }
          if (subs.length === 0 || route.name === 'topics') {
            return <TopicsScreen onboarding={subs.length === 0} onSaved={afterTopicsSaved} />
          }
          switch (route.name) {
            case 'placement':
              return <PlacementScreen onDone={afterPlacement} />
            case 'field':
              return <FieldScreen key={route.fieldId} fieldId={route.fieldId} />
            case 'fieldSettings':
              return (
                <FieldSettingsScreen
                  key={route.fieldId}
                  fieldId={route.fieldId}
                  onSubscriptionsChanged={refreshSubscriptions}
                />
              )
            default:
              return <HomeScreen pendingPlacement={subs.filter((s) => !s.placed).length} />
          }
        }}
      </Loadable>
    </main>
  )
}

function Nav({ route }: { route: Route }) {
  return (
    <nav className="nav" aria-label="Ekranlar">
      {route.name === 'home' ? (
        <a href={hrefOf({ name: 'topics' })}>Konular</a>
      ) : (
        <a href={hrefOf({ name: 'home' })}>Alanların</a>
      )}
    </nav>
  )
}
