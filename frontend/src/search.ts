// Search that forgives how people type on a phone: letter case, Turkish letters and accents do not matter
// ("GIT" finds "Git", a word typed without its Turkish letters still finds it; see search.test.ts), and every
// word must appear.

/** Dotted and dotless i in both cases all count as a plain "i". */
const ANY_I = /[İIı]/g
const PLAIN_I = 'i'
/** Combining marks left after splitting letters from their accents (an accented u becomes u plus a mark). */
const MARKS = /\p{M}/gu
const NOTHING = ''
const WORDS = /\s+/

/** Text in a comparable form: lower-case, without accents, every i the same. */
export function fold(text: string): string {
  return text.replace(ANY_I, PLAIN_I).normalize('NFD').replace(MARKS, NOTHING).toLowerCase()
}

/** The query's words in comparable form; empty when nothing was typed. */
export function queryWords(query: string): string[] {
  return fold(query).split(WORDS).filter(Boolean)
}

/** Every word of the query appears somewhere in one of the texts together. */
export function matchesAll(words: string[], ...texts: string[]): boolean {
  const haystack = fold(texts.join(' '))
  return words.every((word) => haystack.includes(word))
}
