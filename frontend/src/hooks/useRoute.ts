import { useEffect, useState } from 'react'

/** The app's screens. Addresses are Turkish; the notification opens a field with "#/alan/{id}". */
export type Route =
  | { name: 'home' }
  | { name: 'field'; fieldId: string }
  | { name: 'fieldSettings'; fieldId: string }
  | { name: 'fieldEdit'; fieldId: string }
  | { name: 'fieldTopics'; fieldId: string }
  /** request: a field name to start with, e.g. what was searched for and not found */
  | { name: 'newField'; request?: string }
  | { name: 'fields' }
  | { name: 'placement' }
  | { name: 'progress' }
  | { name: 'profile' }

export function hrefOf(route: Route): string {
  switch (route.name) {
    case 'home':
      return '#/'
    case 'field':
      return `#/alan/${route.fieldId}`
    case 'fieldSettings':
      return `#/alan/${route.fieldId}/ayarlar`
    case 'fieldEdit':
      return `#/alan/${route.fieldId}/duzenle`
    case 'fieldTopics':
      return `#/alan/${route.fieldId}/konular`
    case 'newField':
      return route.request ? `#/alan-ekle?ad=${encodeURIComponent(route.request)}` : '#/alan-ekle'
    case 'fields':
      return '#/alanlar'
    case 'placement':
      return '#/seviye'
    case 'progress':
      return '#/ilerleme'
    case 'profile':
      return '#/profil'
  }
}

export function routeOf(hash: string): Route {
  const [path, search = ''] = hash.replace(/^#/, '').split('?')
  const field = path.match(/^\/alan\/([^/]+)(?:\/(ayarlar|duzenle|konular))?$/)
  if (field) {
    const fieldId = decodeURIComponent(field[1])
    if (field[2] === 'ayarlar') return { name: 'fieldSettings', fieldId }
    if (field[2] === 'duzenle') return { name: 'fieldEdit', fieldId }
    if (field[2] === 'konular') return { name: 'fieldTopics', fieldId }
    return { name: 'field', fieldId }
  }
  switch (path) {
    case '/alan-ekle': {
      const request = new URLSearchParams(search).get('ad')
      return request ? { name: 'newField', request } : { name: 'newField' }
    }
    case '/alanlar':
    case '/konular': // the fields tab's earlier address
      return { name: 'fields' }
    case '/seviye':
      return { name: 'placement' }
    case '/ilerleme':
      return { name: 'progress' }
    case '/profil':
      return { name: 'profile' }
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
