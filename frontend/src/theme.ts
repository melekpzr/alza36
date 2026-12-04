import { useState } from 'react'

// Light or dark theme. 'system' follows the device; the choice is a per-device convenience kept in localStorage.

export type Theme = 'system' | 'light' | 'dark'

export const THEMES: Theme[] = ['system', 'light', 'dark']
const STORAGE_KEY = 'alza36.theme'
const THEME_ATTRIBUTE = 'data-theme'

function stored(): Theme {
  try {
    const value = localStorage.getItem(STORAGE_KEY)
    return THEMES.includes(value as Theme) ? (value as Theme) : 'system'
  } catch {
    return 'system'
  }
}

function apply(theme: Theme) {
  if (theme === 'system') {
    document.documentElement.removeAttribute(THEME_ATTRIBUTE)
  } else {
    document.documentElement.setAttribute(THEME_ATTRIBUTE, theme)
  }
}

/** Applies the saved theme; called once before the first render so the page does not flash. */
export function applyStoredTheme() {
  apply(stored())
}

export function useTheme(): [Theme, (theme: Theme) => void] {
  const [theme, setTheme] = useState(stored)
  function choose(next: Theme) {
    setTheme(next)
    apply(next)
    try {
      localStorage.setItem(STORAGE_KEY, next)
    } catch {
      // Without storage the choice lasts until the page is closed
    }
  }
  return [theme, choose]
}
