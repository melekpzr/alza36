import { describe, expect, it } from 'vitest'
import { toBlocks } from './richText'

describe('toBlocks', () => {
  it('splits paragraphs on blank lines', () => {
    expect(toBlocks('Bir.\n\nİki.\n  \nÜç.')).toEqual([
      { kind: 'paragraph', text: 'Bir.' },
      { kind: 'paragraph', text: 'İki.' },
      { kind: 'paragraph', text: 'Üç.' },
    ])
  })

  it('keeps fenced code as a single block with its line breaks', () => {
    expect(toBlocks('Örnek:\n```java\nint a = 1;\n\nint b = 2;\n```\nSon.')).toEqual([
      { kind: 'paragraph', text: 'Örnek:' },
      { kind: 'code', text: 'int a = 1;\n\nint b = 2;' },
      { kind: 'paragraph', text: 'Son.' },
    ])
  })

  it('treats an unclosed fence as code to the end', () => {
    expect(toBlocks('A\n```\nx()')).toEqual([
      { kind: 'paragraph', text: 'A' },
      { kind: 'code', text: 'x()' },
    ])
  })
})
