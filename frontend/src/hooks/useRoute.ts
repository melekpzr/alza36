import { useEffect, useState } from 'react'

/** Uygulamanın ekranları. Adresler Türkçe: #/konular, #/seviye. Boş adres günün soruları. */
export type Route = 'today' | 'topics' | 'placement'

const HASHES: Record<Route, string> = { today: '', topics: '#/konular', placement: '#/seviye' }

function routeOf(hash: string): Route {
  return (Object.keys(HASHES) as Route[]).find((r) => HASHES[r] === hash) ?? 'today'
}

export function navigate(route: Route) {
  const hash = HASHES[route]
  if (hash) {
    window.location.hash = hash
  } else {
    // Hash'i tamamen temizle (adres çubuğunda boş "#" kalmasın) ve dinleyicileri bilgilendir
    history.pushState(null, '', window.location.pathname + window.location.search)
    window.dispatchEvent(new HashChangeEvent('hashchange'))
  }
  window.scrollTo({ top: 0 })
}

export function useRoute(): Route {
  const [route, setRoute] = useState<Route>(() => routeOf(window.location.hash))
  useEffect(() => {
    const update = () => setRoute(routeOf(window.location.hash))
    window.addEventListener('hashchange', update)
    return () => window.removeEventListener('hashchange', update)
  }, [])
  return route
}
