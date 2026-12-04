import type { AnswerResult } from '../api'

interface Props {
  labelledBy: string
  options: string[]
  selected: string | null
  result: AnswerResult | null
  disabled: boolean
  onSelect: (option: string) => void
}

const KEYS = ['A', 'B', 'C', 'D', 'E', 'F']

type OptionState = 'right' | 'wrong' | 'other' | undefined

function stateOf(option: string, result: AnswerResult | null): OptionState {
  if (!result) return undefined
  if (option === result.correctAnswer) return 'right'
  if (option === result.givenAnswer) return 'wrong'
  return 'other'
}

const MARK: Record<'right' | 'wrong', string> = { right: '✓', wrong: '✗' }

/** The options. After answering, the correct one is highlighted and a wrong choice is struck through. */
export function OptionList({ labelledBy, options, selected, result, disabled, onSelect }: Props) {
  return (
    <div className="options" role="radiogroup" aria-labelledby={labelledBy}>
      {options.map((option, i) => {
        const state = stateOf(option, result)
        return (
          <button
            key={option}
            type="button"
            role="radio"
            className="option"
            aria-checked={selected === option}
            data-result={state}
            disabled={disabled}
            onClick={() => onSelect(option)}
          >
            <span className="option-key" aria-hidden="true">
              {state === 'right' || state === 'wrong' ? MARK[state] : KEYS[i]}
            </span>
            <span className="option-text">{state === 'right' ? <span className="marked">{option}</span> : option}</span>
          </button>
        )
      })}
    </div>
  )
}
