import Icon from './Icon'

const SPECIES = { DOG: 'Куче', CAT: 'Котка' }
const SIZE = { SMALL: 'Малък', MEDIUM: 'Среден', LARGE: 'Голям' }

function formatAge(ageMonths) {
  const years = Math.floor(ageMonths / 12)
  const months = ageMonths % 12
  if (years === 0) return `${months} м.`
  if (months === 0) return `${years} г.`
  return `${years} г. и ${months} м.`
}

function yesNo(value) {
  if (value == null) return '–'
  return value ? 'Да' : 'Не'
}

/** One small fact tile, as on the animal's own page: icon, label, value. */
function FactTile({ icon, label, value, className = '' }) {
  return (
    <div className={`flex min-w-0 items-center gap-2 rounded-2xl border border-deep/10 bg-white/80 px-2.5 py-2 ${className}`}>
      <span className="flex size-7 shrink-0 items-center justify-center rounded-lg bg-mint text-teal">
        <Icon name={icon} className="size-4" />
      </span>
      <span className="min-w-0">
        <span className="block font-sans text-xs text-deep/60">{label}</span>
        <span className="block truncate font-sans text-sm font-bold text-deep">{value}</span>
      </span>
    </div>
  )
}

/**
 * The animal the person applies for: photo, name and the facts tiles from its page
 * (species, age, size, vaccines, neutering). On phones it sits above the form, from lg it is
 * the right column next to it.
 */
export default function AnimalPanel({ animal }) {
  const facts = [
    { icon: 'paw', label: 'Вид', value: animal ? SPECIES[animal.species] : '–' },
    { icon: 'cake', label: 'Възраст', value: animal ? formatAge(animal.ageMonths) : '–' },
    { icon: 'ruler', label: 'Размер', value: animal ? (SIZE[animal.size] ?? '–') : '–' },
    { icon: 'syringe', label: 'Ваксини', value: yesNo(animal?.vaccinated) },
    { icon: 'shield', label: 'Кастрация', value: yesNo(animal?.neutered) },
  ]

  return (
    <aside className="flex flex-col gap-3">
      {/* Photo with the name on a glass label over it, as on the animal's own page. */}
      <div className="relative flex h-40 items-center justify-center overflow-hidden rounded-[24px] bg-linear-to-br from-mint to-peach/30 lg:h-52">
        {animal?.photoUrl ? (
          <img src={animal.photoUrl} alt={animal.name} className="absolute inset-0 size-full object-cover" />
        ) : (
          <Icon name="paw" className="mb-14 size-16 text-teal/25" />
        )}
        <div className="absolute inset-x-2 bottom-2 rounded-2xl border border-white/70 bg-white/70 px-4 py-2.5 backdrop-blur-md">
          <p className="font-sans text-[0.6875rem] font-bold tracking-wider text-deep/60 uppercase">Кандидатствате за</p>
          <p className="truncate text-2xl leading-tight font-bold text-deep">{animal ? animal.name : 'Зареждане…'}</p>
        </div>
      </div>
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-2">
        {facts.map((fact, index) => (
          <FactTile key={fact.label} {...fact} className={index === facts.length - 1 ? 'col-span-2 sm:col-span-1 lg:col-span-2' : ''} />
        ))}
      </div>
    </aside>
  )
}
