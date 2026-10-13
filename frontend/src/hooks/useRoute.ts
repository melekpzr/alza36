import { useEffect, useState } from 'react'

/** Uygulamanın ekranları. Adresler Türkçe; bildirim de "#/alan/{id}" ile alanı açar. */
export type Route =
  | { name: 'home' }
  | { name: 'field'; fieldId: string }
  | { name: 'fieldSettings'; fieldId: string }
  | { name: 'newField' }
  | { name: 'topics' }
  | { name: 'placement' }

export function hrefOf(route: Route): string {
  switch (route.name) {
    case 'home':
      return '#/'
    case 'field':
      return `#/alan/${route.fieldId}`
    case 'fieldSettings':
      return `#/alan/${route.fieldId}/ayarlar`
    case 'newField':
      return '#/alan-ekle'
    case 'topics':
      return '#/konular'
    case 'placement':
      return '#/seviye'
  }
}

export function routeOf(hash: string): Route {
  const path = hash.replace(/^#/, '')
  const field = path.match(/^\/alan\/([^/]+)(\/ayarlar)?$/)
  if (field) {
    const fieldId = decodeURIComponent(field[1])
    return field[2] ? { name: 'fieldSettings', fieldId } : { name: 'field', fieldId }
  }
  switch (path) {
    case '/alan-ekle':
      return { name: 'newField' }
    case '/konular':
      return { name: 'topics' }
    case '/seviye':
      return { name: 'placement' }
    default:
      return { name: 'home' }
  }
}

export function navigate(route: Route) {
  window.location.hash = hrefOf(route)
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
