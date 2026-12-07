import { FILTERS } from './labels'

/** The three filter groups (species, age, size). `values` are the chosen values, '' means all. */
export default function CatalogFilters({ values, onChange }) {
  return (
    <div className="flex flex-col gap-4 rounded-[28px] border border-white/70 bg-white/60 p-4 shadow-soft backdrop-blur-md md:p-5 lg:flex-row lg:items-center lg:gap-8">
      {FILTERS.map((filter) => (
        <fieldset key={filter.name} className="flex min-w-0 flex-col gap-2 lg:flex-row lg:items-center lg:gap-3">
          <legend className="sr-only">{filter.label}</legend>
          <span aria-hidden="true" className="font-sans text-xs font-bold tracking-wider text-deep/60 uppercase">
            {filter.label}
          </span>
          {/* On phones the buttons of one group scroll sideways instead of wrapping */}
          <div className="-mx-1 flex gap-2 overflow-x-auto px-1 pb-1 lg:pb-0">
            {filter.options.map((option) => {
              const active = (values[filter.name] ?? '') === option.value
              return (
                <button
                  key={option.value}
                  type="button"
                  aria-pressed={active}
                  onClick={() => onChange(filter.name, option.value)}
                  className={`h-10 shrink-0 cursor-pointer rounded-pill px-4 font-sans text-sm font-bold whitespace-nowrap transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal ${
                    active
                      ? 'bg-teal text-white shadow-soft'
                      : 'border border-deep/10 bg-white/80 text-deep hover:bg-mint'
                  }`}
                >
                  {option.label}
                </button>
              )
            })}
          </div>
        </fieldset>
      ))}
    </div>
  )
}