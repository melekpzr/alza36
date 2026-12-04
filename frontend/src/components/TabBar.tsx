import { hrefOf, type Route } from '../hooks/useRoute'
import { Icon, type IconName } from './Icon'
import { t } from '../i18n'

interface Tab {
  route: Route
  icon: IconName
  label: string
  /** Screens that belong to this tab, so it stays highlighted on them. */
  owns: Route['name'][]
}

const TABS: Tab[] = [
  { route: { name: 'home' }, icon: 'today', label: t.tabs.today, owns: ['home', 'field'] },
  {
    route: { name: 'fields' },
    icon: 'fields',
    label: t.tabs.fields,
    owns: ['fields', 'newField', 'placement', 'fieldEdit', 'fieldTopics', 'fieldSettings'],
  },
  { route: { name: 'progress' }, icon: 'progress', label: t.tabs.progress, owns: ['progress'] },
  { route: { name: 'profile' }, icon: 'profile', label: t.tabs.profile, owns: ['profile'] },
]

/** The main screens. A bar at the bottom on phones, a row in the header on wide screens. */
export function TabBar({ route }: { route: Route }) {
  return (
    <nav className="tabs" aria-label={t.app.navLabel}>
      {TABS.map((tab) => (
        <a
          key={tab.route.name}
          href={hrefOf(tab.route)}
          aria-current={tab.owns.includes(route.name) ? 'page' : undefined}
        >
          <Icon name={tab.icon} />
          <span>{tab.label}</span>
        </a>
      ))}
    </nav>
  )
}
