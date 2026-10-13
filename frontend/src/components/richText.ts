/** AI metnini güvenli biçimde bloklara ayırır: paragraflar ve ``` ile çevrili kod blokları. */
export type Block = { kind: 'paragraph'; text: string } | { kind: 'code'; text: string }

export function toBlocks(text: string): Block[] {
  const blocks: Block[] = []
  const parts = text.split(/```[^\n]*\n?/)
  parts.forEach((part, i) => {
    if (i % 2 === 1) {
      const code = part.replace(/\n+$/, '')
      if (code) blocks.push({ kind: 'code', text: code })
      return
    }
    part
      .split(/\n\s*\n/)
      .map((p) => p.trim())
      .filter(Boolean)
      .forEach((p) => blocks.push({ kind: 'paragraph', text: p }))
  })
  return blocks
}
