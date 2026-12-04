import ts from 'typescript'
import { describe, expect, it } from 'vitest'

/**
 * Keeps the code style rules (see CLAUDE.md):
 * - comments are English,
 * - no display text in code: every text on screen comes from src/i18n.
 *
 * Exempt: the translation files themselves and the demo content (sample questions and fields are data, not UI).
 */
const SOURCES = import.meta.glob<string>('./**/*.{ts,tsx}', { query: '?raw', import: 'default', eager: true })
const EXEMPT = ['i18n/', 'api/demoCatalog.ts', 'api/demoQuestions.ts']
const TURKISH_LETTERS = /[çğıöşüÇĞİÖŞÜ]/
/** Attributes whose value is read by people (screen readers, tooltips, placeholders). */
const TEXT_ATTRIBUTES = new Set(['placeholder', 'title', 'alt', 'aria-label', 'label'])
const LETTERS = /\p{L}{2,}/u
const RELATIVE_PREFIX = './'

const files = Object.entries(SOURCES)
  .map(([path, text]) => ({ name: path.slice(RELATIVE_PREFIX.length), text }))
  .filter(({ name }) => !EXEMPT.some((prefix) => name.startsWith(prefix)))

function commentsOf(text: string, jsx: boolean): string[] {
  const scanner = ts.createScanner(ts.ScriptTarget.Latest, false, jsx ? ts.LanguageVariant.JSX : ts.LanguageVariant.Standard, text)
  const comments: string[] = []
  for (let token = scanner.scan(); token !== ts.SyntaxKind.EndOfFileToken; token = scanner.scan()) {
    if (token === ts.SyntaxKind.SingleLineCommentTrivia || token === ts.SyntaxKind.MultiLineCommentTrivia) {
      comments.push(scanner.getTokenText())
    }
  }
  return comments
}

function displayTextsOf(name: string, text: string): string[] {
  const source = ts.createSourceFile(name, text, ts.ScriptTarget.Latest, true, name.endsWith('x') ? ts.ScriptKind.TSX : ts.ScriptKind.TS)
  const found: string[] = []
  const visit = (node: ts.Node) => {
    if (ts.isJsxText(node) && LETTERS.test(node.text)) {
      found.push(node.text.trim())
    } else if (ts.isJsxAttribute(node) && TEXT_ATTRIBUTES.has(node.name.getText()) && node.initializer && ts.isStringLiteral(node.initializer) && LETTERS.test(node.initializer.text)) {
      found.push(`${node.name.getText()}="${node.initializer.text}"`)
    } else if ((ts.isStringLiteral(node) || ts.isNoSubstitutionTemplateLiteral(node) || ts.isTemplateLiteralToken(node)) && TURKISH_LETTERS.test(node.text)) {
      found.push(node.text)
    }
    ts.forEachChild(node, visit)
  }
  visit(source)
  return found
}

describe('code style', () => {
  it('has English comments only', () => {
    const turkish = files.flatMap(({ name, text }) =>
      commentsOf(text, name.endsWith('x'))
        .filter((c) => TURKISH_LETTERS.test(c))
        .map((c) => `${name}: ${c}`),
    )
    expect(turkish).toEqual([])
  })

  it('keeps display text in src/i18n', () => {
    const texts = files
      .filter(({ name }) => !name.endsWith('.test.ts'))
      .flatMap(({ name, text }) => displayTextsOf(name, text).map((found) => `${name}: ${found}`))
    expect(texts).toEqual([])
  })
})
