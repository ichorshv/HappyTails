import { Fragment } from 'react'
import { GLASS } from '../admin/styles'
import Icon from './Icon'

const STEPS = [
  { number: 1, label: 'Лични' },
  { number: 2, label: 'Дом' },
  { number: 3, label: 'Опит' },
]

/**
 * Left rail of the form: a back button on its own above (on phones: to the left of) a glass pill
 * with the three numbered steps. Any step can be opened, forward or back.
 */
export default function StepIndicator({ current, onSelect, onBack }) {
  return (
    <nav aria-label="Стъпки на формуляра" className="flex items-center justify-center gap-3 lg:flex-col">
      <button
        type="button"
        onClick={onBack}
        disabled={current === 1}
        aria-label="Към предишната стъпка"
        className="flex size-12 shrink-0 cursor-pointer items-center justify-center rounded-full border border-deep/15 bg-white text-deep shadow-[0_6px_18px_-8px_rgb(1_55_64/0.45)] transition hover:-translate-y-px hover:border-teal hover:text-teal disabled:cursor-not-allowed disabled:opacity-50 disabled:hover:translate-y-0 disabled:hover:border-deep/15 disabled:hover:text-deep"
      >
        <Icon name="chevron-left" className="size-6 transition lg:rotate-90" />
      </button>
      <ol className={`flex flex-1 items-center justify-center gap-2 rounded-full p-3 lg:w-[5.5rem] lg:flex-none lg:flex-col lg:py-6 ${GLASS}`}>
        {STEPS.map(({ number, label }, index) => {
          const active = number === current
          const done = number < current
          return (
            <Fragment key={number}>
              {index > 0 && <li aria-hidden="true" className="h-px w-8 bg-deep/20 lg:h-10 lg:w-px" />}
              <li className="flex flex-col items-center gap-1">
                <button
                  type="button"
                  disabled={active}
                  onClick={() => onSelect(number)}
                  aria-current={active ? 'step' : undefined}
                  aria-label={`Стъпка ${number}: ${label}`}
                  className={`flex size-10 items-center justify-center rounded-full text-lg font-bold transition ${
                    active
                      ? 'bg-linear-to-r from-leaf to-teal text-white shadow-[0_6px_18px_-8px_color-mix(in_oklab,var(--color-teal)_60%,transparent)]'
                      : done
                        ? 'cursor-pointer border border-teal bg-white text-teal hover:bg-mint'
                        : 'cursor-pointer border border-deep/15 bg-white/60 text-deep/60 hover:bg-white'
                  }`}
                >
                  {number}
                </button>
                <span className="font-sans text-sm font-bold text-deep">{label}</span>
              </li>
            </Fragment>
          )
        })}
      </ol>
    </nav>
  )
}