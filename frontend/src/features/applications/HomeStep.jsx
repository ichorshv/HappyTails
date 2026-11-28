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
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-bold text-ink">Кое от избраните полета важи за вас?</h2>
        <div role="group" aria-label="Живея в" className="flex items-center gap-1 rounded-pill bg-white/40 p-1 text-sm font-bold text-ink">
          <span className="px-3">Живея в</span>
          {HOUSING.map(({ value, label, icon }) => {
            const selected = form.housingType === value
            return (
              <button
                key={value}
                type="button"
                aria-pressed={selected}
                onClick={() => onChange('housingType', value)}
                className={`flex items-center gap-1 rounded-pill px-3 py-1.5 transition ${selected ? 'bg-white shadow-soft' : 'hover:bg-white/50'}`}
              >
                <Icon name={icon} className="size-4 text-[#4a5e2a]" />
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
              className={`relative rounded-[24px] p-4 text-left shadow-soft transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ink ${
                selected ? 'bg-white/90 ring-2 ring-[#4a5e2a]' : 'bg-white/50 hover:bg-white/70'
              }`}
            >
              <span
                aria-hidden="true"
                className={`absolute right-3 top-3 flex size-6 items-center justify-center rounded-full border ${
                  selected ? 'border-[#4a5e2a] bg-[#4a5e2a] text-white' : 'border-ink/30 bg-white/60'
                }`}
              >
                {selected && <Icon name="check" className="size-4" />}
              </span>
              <span className="flex items-center gap-3 pr-8">
                <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-[#dbe5cb] text-[#4a5e2a]">
                  <Icon name={icon} className="size-5" />
                </span>
                <span className="font-bold text-ink">{label}</span>
              </span>
              <span className="mt-3 block text-center text-sm text-ink/80">{hint}</span>
            </button>
          )
        })}
      </div>

      <div className="rounded-[24px] bg-white/50 p-3 shadow-soft">
        <div className="flex flex-wrap items-center gap-2">
          <span className="flex items-center gap-2 pr-1 text-sm font-bold text-ink">
            <Icon name="clock" className="size-5 text-[#4a5e2a]" />
            Сам вкъщи на ден:
          </span>
          {HOURS.map((hours) => {
            const selected = form.hoursAlonePerDay === hours
            return (
              <button
                key={hours}
                type="button"
                aria-pressed={selected}
                onClick={() => onChange('hoursAlonePerDay', hours)}
                className={`rounded-pill px-4 py-1.5 text-sm font-bold transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ink ${
                  selected ? 'bg-[#4a5e2a] text-white' : 'bg-white/70 text-ink hover:bg-white'
                }`}
              >
                {hoursLabel(hours)}
              </button>
            )
          })}
        </div>
        {errors.hoursAlonePerDay && <p className="mt-2 px-1 text-sm font-bold text-danger">{errors.hoursAlonePerDay}</p>}
      </div>
    </div>
  )
}