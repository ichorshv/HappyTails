import Icon from './Icon'

const HOUSING = [
  { value: 'HOUSE', label: 'Къща', icon: 'home' },
  { value: 'APARTMENT', label: 'Апартамент', icon: 'building' },
]

const FLAGS = [
  { field: 'hasChildrenUnder6', label: 'Деца под 6 години', hint: 'Живеят постоянно вкъщи', icon: 'smile' },
  { field: 'hasYard', label: 'Имам двор', hint: 'Ограден или неограден', icon: 'sprout' },
  { field: 'hasDogs', label: 'Имам куче', hint: 'Едно или повече', icon: 'paw' },
  { field: 'hasCats', label: 'Имам котка', hint: 'Една или повече', icon: 'cat' },
]

const HOURS = [0, 2, 4, 6, 8, 10]

// 10 means "10 or more hours".
function hoursLabel(hours) {
  if (hours === 0) return '0 ч.'
  if (hours === 10) return '10+'
  return `до ${hours}`
}

/** Step 2: housing conditions. */
export default function HomeStep({ form, errors, onChange }) {
  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-bold text-deep">Кое от избраните полета важи за вас?</h2>
        <div
          role="group"
          aria-label="Живея в"
          className="flex items-center gap-1 rounded-pill border border-deep/15 bg-white p-1 font-sans text-sm font-bold text-deep"
        >
          <span className="px-3">Живея в:</span>
          {HOUSING.map(({ value, label, icon }) => {
            const selected = form.housingType === value
            return (
              <button
                key={value}
                type="button"
                aria-pressed={selected}
                onClick={() => onChange('housingType', value)}
                className={`flex min-h-11 items-center gap-1 rounded-pill px-3 py-1.5 transition ${selected ? 'bg-deep text-white' : 'hover:bg-white/60'}`}
              >
                <Icon name={icon} className="size-4 text-teal" />
                {label}
              </button>
            )
          })}
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        {FLAGS.map(({ field, label, hint, icon }) => {
          const selected = form[field]
          return (
            <button
              key={field}
              type="button"
              aria-pressed={selected}
              onClick={() => onChange(field, !selected)}
              className={`relative rounded-2xl border p-4 text-left transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-leaf ${
                selected ? 'border-teal bg-mint/50 ring-1 ring-teal' : 'border-deep/15 bg-white hover:border-teal/50'
              }`}
            >
              <span
                aria-hidden="true"
                className={`absolute right-3 top-3 flex size-6 items-center justify-center rounded-full border ${
                  selected ? 'border-teal bg-teal text-white' : 'border-deep/25 bg-white/60'
                }`}
              >
                {selected && <Icon name="check" className="size-4" />}
              </span>
              <span className="flex items-center gap-3 pr-8">
                <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-mint text-teal">
                  <Icon name={icon} className="size-5" />
                </span>
                <span className="font-bold text-deep">{label}</span>
              </span>
              <span className="mt-3 block text-center font-sans text-sm text-deep/80">{hint}</span>
            </button>
          )
        })}
      </div>

      <div className="rounded-2xl border border-deep/10 bg-paper/60 p-4">
        <span className="mb-3 flex items-center gap-2 font-sans text-sm font-bold text-deep">
          <Icon name="clock" className="size-5 text-teal" />
          Сам вкъщи на ден:
        </span>
        <div className="grid grid-cols-3 gap-2 sm:grid-cols-6">
          {HOURS.map((hours) => {
            const selected = form.hoursAlonePerDay === hours
            return (
              <button
                key={hours}
                type="button"
                aria-pressed={selected}
                onClick={() => onChange('hoursAlonePerDay', hours)}
                className={`min-h-11 rounded-pill px-4 py-1.5 font-sans text-sm font-bold transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-leaf ${
                  selected ? 'bg-linear-to-r from-leaf to-teal text-white' : 'border border-deep/15 bg-white text-deep hover:border-teal/50'
                }`}
              >
                {hoursLabel(hours)}
              </button>
            )
          })}
        </div>
        {errors.hoursAlonePerDay && <p className="mt-2 px-1 font-sans text-sm font-bold text-danger">{errors.hoursAlonePerDay}</p>}
      </div>
    </div>
  )
}