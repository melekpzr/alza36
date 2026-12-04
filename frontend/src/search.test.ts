import { describe, expect, it } from 'vitest'
import { fold, matchesAll, queryWords } from './search'

describe('search', () => {
  it.each([
    ['GIT', 'Git sürüm kontrolü'],
    ['yuzme', 'Havuzda Yüzme'],
    ['Ingilizce', 'B1 İngilizce Kelimeler'],
    ['INGILIZCE', 'B1 İngilizce Kelimeler'],
    ['ıngilizce', 'B1 İngilizce Kelimeler'],
    ['surum', 'Git sürüm kontrolü'],
    ['çocuk gelişimi', 'Cocuk Gelisimi'],
  ])('%s finds %s', (query, name) => {
    expect(matchesAll(queryWords(query), name)).toBe(true)
  })

  it('needs every word, in any of the texts', () => {
    expect(matchesAll(queryWords('kubernetes pod'), 'Kubernetes', "Pod'lar")).toBe(true)
    expect(matchesAll(queryWords('kubernetes helm'), 'Kubernetes', "Pod'lar")).toBe(false)
  })

  it('ignores extra spaces', () => {
    expect(queryWords('  git   dal ')).toEqual(['git', 'dal'])
    expect(queryWords('   ')).toEqual([])
    expect(fold('Şİ')).toBe('si')
  })
})
