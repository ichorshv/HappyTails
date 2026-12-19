import { FILTERS } from './labels'

/** The three filter groups (species, age, size). `values` are the chosen values, '' means all. */
export default function CatalogFilters({ values, onChange, onClear }) {
  const anyActive = FILTERS.some((filter) => (values[filter.name] ?? '') !== '')

  return (
    <div className="flex flex-col gap-4 rounded-[28px] border border-white/70 bg-white/60 p-4 shadow-soft backdrop-blur-md md:p-5 lg:flex-row lg:flex-wrap lg:items-center lg:gap-x-6 lg:gap-y-4">
      {FILTERS.map((filter) => (
        <fieldset key={filter.name} className="flex min-w-0 flex-col gap-2 lg:flex-row lg:items-center lg:gap-3">
          <legend className="sr-only">{filter.label}</legend>
          <span aria-hidden="true" className="font-sans text-xs font-bold tracking-wider text-deep/60 uppercase">
            {filter.label}
          </span>
          <div className="flex flex-wrap gap-2">
            {filter.options.map((option) => {
              const active = (values[filter.name] ?? '') === option.value
              return (
                <button
                  key={option.value}
                  type="button"
                  aria-pressed={active}
                  onClick={() => onChange(filter.name, option.value)}
                  className={`h-10 cursor-pointer rounded-pill px-3.5 font-sans text-sm font-bold whitespace-nowrap transition active:scale-95 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal ${
                    active
                      ? 'bg-teal text-white shadow-soft'
                      : 'border border-deep/10 bg-white/80 text-deep hover:-translate-y-px hover:bg-mint'
                  }`}
                >
                  {option.label}
                </button>
              )
            })}
          </div>
        </fieldset>
      ))}
      {anyActive && (
        <button
          type="button"
          onClick={onClear}
          className="inline-flex h-10 cursor-pointer items-center gap-1.5 self-start rounded-pill px-3 font-sans text-sm font-bold text-teal underline-offset-4 transition hover:text-deep hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal lg:self-center"
        >
          <svg aria-hidden="true" viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round">
            <path d="M6 6l12 12M18 6 6 18" />
          </svg>
          Изчисти филтрите
        </button>
      )}
    </div>
  )
}