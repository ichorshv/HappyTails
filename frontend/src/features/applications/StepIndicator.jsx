import { Fragment } from 'react'
import Icon from './Icon'

const STEPS = [
  { number: 1, label: 'Лични' },
  { number: 2, label: 'Дом' },
  { number: 3, label: 'Опит' },
]

/** Left rail of the form: back button and three numbered steps. A finished step can be clicked to go back. */
export default function StepIndicator({ current, onSelect, onBack }) {
  return (
    <nav aria-label="Стъпки на формуляра">
      <ol className="flex items-center justify-center gap-2 rounded-full bg-white/40 p-3 shadow-soft backdrop-blur-sm lg:h-full lg:flex-col lg:py-6">
        <li>
          <button
            type="button"
            onClick={onBack}
            disabled={current === 1}
            aria-label="Към предишната стъпка"
            className="flex size-10 items-center justify-center rounded-full border border-[#4a5e2a]/40 bg-white/70 text-[#4a5e2a] transition hover:bg-white disabled:cursor-not-allowed disabled:opacity-40"
          >
            <Icon name="chevron-left" />
          </button>
        </li>
        {STEPS.map(({ number, label }, index) => {
          const active = number === current
          const done = number < current
          return (
            <Fragment key={number}>
              {index > 0 && <li aria-hidden="true" className="h-px w-8 bg-[#4a5e2a]/30 lg:h-full lg:min-h-8 lg:w-px" />}
              <li className="flex flex-col items-center gap-1">
                <button
                  type="button"
                  disabled={!done}
                  onClick={() => onSelect(number)}
                  aria-current={active ? 'step' : undefined}
                  aria-label={`Стъпка ${number}: ${label}`}
                  className={`flex size-10 items-center justify-center rounded-full text-lg font-bold transition ${
                    active
                      ? 'bg-[#4a5e2a] text-white'
                      : done
                        ? 'cursor-pointer border border-[#4a5e2a] bg-white text-[#4a5e2a] hover:bg-[#dbe5cb]'
                        : 'border border-[#4a5e2a]/30 bg-white/70 text-[#4a5e2a]/60'
                  }`}
                >
                  {number}
                </button>
                <span className="text-xs font-bold text-ink">{label}</span>
              </li>
            </Fragment>
          )
        })}
      </ol>
    </nav>
  )
}