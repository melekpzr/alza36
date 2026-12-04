import fish from '../assets/fish.png'

/** The goldfish from the logo, for empty, waiting and finished states. Decorative. */
export function Fish({ className }: { className: string }) {
  return <img className={className} src={fish} alt="" />
}
