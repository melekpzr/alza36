import { useEffect } from 'react'
import { api, type TopicSubscription } from './api'
import { authApi } from './api/auth'
import { useSession, type Account } from './api/session'
import { Loadable } from './components/Loadable'
import { TabBar } from './components/TabBar'
import { useLoad } from './hooks/useLoad'
import { hrefOf, navigate, useRoute } from './hooks/useRoute'
import { FieldEditScreen } from './screens/FieldEditScreen'
import { FieldScreen } from './screens/FieldScreen'
import { FieldsScreen } from './screens/FieldsScreen'
import { FieldTopicsScreen } from './screens/FieldTopicsScreen'
import { FieldSettingsScreen } from './screens/FieldSettingsScreen'
import { HomeScreen } from './screens/HomeScreen'
import { LoginScreen } from './screens/LoginScreen'
import { NewFieldScreen } from './screens/NewFieldScreen'
import { PlacementScreen } from './screens/PlacementScreen'
import { ProfileScreen } from './screens/ProfileScreen'
import { ProgressScreen } from './screens/ProgressScreen'
import { resyncPush } from './push'
import { t } from './i18n'
import logo from './assets/logo.png'

/** The sign-in screen when not signed in. Demo mode has no sign-in. */
export function App() {
  const current = useSession()
  if (api.demo) {
    return <Workspace account={null} />
  }
  if (!current) {
    return (
      <main className="app">
        <header className="top">
          <div className="top-row">
            <h1 className="wordmark">
              <img className="wordmark-logo" src={logo} alt="" />
              {t.app.name}
            </h1>
          </div>
        </header>
        <LoginScreen />
      </main>
    )
  }
  // Signing in with another account rebuilds every screen's state from scratch
  return <Workspace key={current.account.id} account={current.account} />
}

/**
 * Decides which screen to show. Without selected topics (first launch) topic selection or adding a field is
 * shown; the other addresses open once topics are selected.
 */
function Workspace({ account }: { account: Account | null }) {
  const route = useRoute()
  useEffect(() => {
    if (account) void resyncPush()
  }, [account])
  const subscriptions = useLoad(api.subscriptions, t.errors.loadSubscriptions)
  const ready = subscriptions.state.status === 'ready'
  const onboarding = subscriptions.state.status === 'ready' && subscriptions.state.data.length === 0
  const showTabs = ready && !onboarding

  function afterTopicsSaved(saved: TopicSubscription[]) {
    subscriptions.update(() => saved)
    navigate({ name: saved.some((s) => !s.placed) ? 'placement' : saved.length === 0 ? 'fields' : 'home' })
  }

  function afterPlacement() {
    void subscriptions.refresh()
    navigate({ name: 'home' })
  }

  const refreshSubscriptions = () => void subscriptions.refresh()

  return (
    <main className="app" data-tabs={showTabs}>
      <header className="top">
        <div className="top-row">
          <h1 className="wordmark">
            <a href={hrefOf({ name: 'home' })}>
              <img className="wordmark-logo" src={logo} alt="" />
              {t.app.name}
            </a>
          </h1>
          {showTabs && <TabBar route={route} />}
          {/* Without tabs the profile screen is out of reach, so signing out stays in the header */}
          {!showTabs && account && (
            <button type="button" className="link" onClick={() => void authApi.signOut()}>
              {t.app.signOut}
            </button>
          )}
        </div>
        {api.demo && (
          <p className="demo-note">{t.app.demoNote}</p>
        )}
      </header>

      <Loadable
        state={subscriptions.state}
        loadingText={t.app.loading}
        errorTitle={t.app.subscriptionsFailed}
        onRetry={subscriptions.reload}
      >
        {(subs) => {
          if (route.name === 'newField') {
            return (
              <NewFieldScreen
                key={route.request ?? ''}
                initialRequest={route.request ?? ''}
                onSubscriptionsChanged={refreshSubscriptions}
              />
            )
          }
          // Reachable from the fields tab, so they open even before any topic is selected
          if (route.name === 'fieldEdit') {
            return <FieldEditScreen key={route.fieldId} fieldId={route.fieldId} onSubscriptionsChanged={refreshSubscriptions} />
          }
          if (route.name === 'fieldTopics') {
            return <FieldTopicsScreen key={route.fieldId} fieldId={route.fieldId} onSaved={afterTopicsSaved} />
          }
          if (subs.length === 0 || route.name === 'fields') {
            return <FieldsScreen onboarding={subs.length === 0} />
          }
          switch (route.name) {
            case 'placement':
              return <PlacementScreen onDone={afterPlacement} />
            case 'progress':
              return <ProgressScreen />
            case 'profile':
              return <ProfileScreen account={account} />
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
