/** Safely splits AI text into blocks: paragraphs and ``` fenced code blocks. */
export type Block = { kind: 'paragraph'; text: string } | { kind: 'code'; text: string }

export function toBlocks(text: string): Block[] {
  const blocks: Block[] = []
  const parts = text.split(/```[^\n]*\n?/)
  parts.forEach((part, i) => {
    if (i % 2 === 1) {
      const code = trimTrailingNewlines(part)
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

/** Drops trailing line breaks. A loop instead of a regex (/\n+$/): no backtracking on long text, linear time. */
function trimTrailingNewlines(text: string): string {
  let end = text.length
  while (end > 0 && text[end - 1] === '\n') end--
  return text.slice(0, end)
}
