import { MAX_LEVEL, levelName } from '../levels'
import { t } from '../i18n'

/** Level: a five-part meter and its name. */
export function LevelMeter({ level }: { level: number }) {
  return (
    <span className="level" aria-label={t.levels.label(level, MAX_LEVEL, levelName(level))}>
      <span className="level-pips" aria-hidden="true">
        {Array.from({ length: MAX_LEVEL }, (_, i) => (
          <span key={i} data-on={i < level} />
        ))}
      </span>
      <span className="level-name">{levelName(level)}</span>
    </span>
  )
}
