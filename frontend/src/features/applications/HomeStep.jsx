import ChoiceCard from './ChoiceCard'

const HOUSING = [
  { value: 'APARTMENT', label: 'Апартамент' },
  { value: 'HOUSE', label: 'Къща' },
]

const FLAGS = [
  { field: 'hasChildrenUnder6', label: 'Деца под 6 години' },
  { field: 'hasYard', label: 'Имам двор' },
  { field: 'hasDogs', label: 'Имам куче' },
  { field: 'hasCats', label: 'Имам котка' },
]

// The last chip means "10 or more hours".
const HOURS = [0, 2, 4, 6, 8, 10]

/** Step 2: housing conditions. */
export default function HomeStep({ form, errors, onChange }) {
  return (
    <div className="space-y-6">
      <fieldset>
        <legend className="mb-2 px-5 text-sm font-bold text-ink">Къде живеете?</legend>
        <div className="grid grid-cols-2 gap-3">
          {HOUSING.map(({ value, label }) => (
            <ChoiceCard key={value} selected={form.housingType === value} onClick={() => onChange('housingType', value)}>
              {label}
            </ChoiceCard>
          ))}
        </div>
      </fieldset>

      <fieldset>
        <legend className="mb-2 px-5 text-sm font-bold text-ink">Какво важи за вас? (изберете всичко подходящо)</legend>
        <div className="grid gap-3 sm:grid-cols-2">
          {FLAGS.map(({ field, label }) => (
            <ChoiceCard key={field} selected={form[field]} onClick={() => onChange(field, !form[field])}>
              {label}
            </ChoiceCard>
          ))}
        </div>
      </fieldset>

      <fieldset>
        <legend className="mb-2 px-5 text-sm font-bold text-ink">Колко часа дневно животното ще остава само?</legend>
        <div className="flex flex-wrap gap-3">
          {HOURS.map((hours) => (
            <ChoiceCard
              key={hours}
              rounded="rounded-pill"
              selected={form.hoursAlonePerDay === hours}
              onClick={() => onChange('hoursAlonePerDay', hours)}
            >
              {hours === 10 ? '10+' : hours}
            </ChoiceCard>
          ))}
        </div>
        {errors.hoursAlonePerDay && <p className="mt-2 px-5 text-sm font-bold text-danger">{errors.hoursAlonePerDay}</p>}
      </fieldset>
    </div>
  )
}