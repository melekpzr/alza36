import { toBlocks } from './textBlocks'

/** Shows AI-written text as paragraphs and code blocks. HTML is not interpreted. */
export function RichText({ text }: { text: string }) {
  return (
    <>
      {toBlocks(text).map((block, i) =>
        block.kind === 'code' ? (
          <pre key={i} className="code">
            <code>{block.text}</code>
          </pre>
        ) : (
          <p key={i}>{block.text}</p>
        ),
      )}
    </>
  )
}
