import { Fragment } from 'react'

const STEPS = [
  { number: 1, label: 'Лични' },
  { number: 2, label: 'Дом' },
  { number: 3, label: 'Опит' },
]

/** Left rail of the form: three numbered steps. A finished step can be clicked to go back. */
export default function StepIndicator({ current, onSelect }) {
  return (
    <nav aria-label="Стъпки на формуляра">
      <ol className="flex items-center justify-center gap-2 rounded-full bg-white/50 p-3 shadow-soft backdrop-blur-sm lg:h-full lg:flex-col lg:py-6">
        {STEPS.map(({ number, label }, index) => {
          const active = number === current
          const done = number < current
          return (
            <Fragment key={number}>
              {index > 0 && <li aria-hidden="true" className="h-px w-8 bg-deep/25 lg:h-full lg:min-h-8 lg:w-px" />}
              <li className="flex flex-col items-center gap-1">
                <button
                  type="button"
                  disabled={!done}
                  onClick={() => onSelect(number)}
                  aria-current={active ? 'step' : undefined}
                  aria-label={`Стъпка ${number}: ${label}`}
                  className={`flex size-10 items-center justify-center rounded-full text-lg font-bold transition ${
                    active
                      ? 'bg-deep text-white'
                      : done
                        ? 'cursor-pointer bg-mint text-deep hover:bg-leaf hover:text-white'
                        : 'bg-white/70 text-deep/60'
                  }`}
                >
                  {number}
                </button>
                <span className="text-xs font-bold text-deep">{label}</span>
              </li>
            </Fragment>
          )
        })}
      </ol>
    </nav>
  )
}