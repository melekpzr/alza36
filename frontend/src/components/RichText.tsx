import { toBlocks } from './richText'

/** AI'ın yazdığı metni paragraf ve kod blokları olarak gösterir. HTML yorumlanmaz. */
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
