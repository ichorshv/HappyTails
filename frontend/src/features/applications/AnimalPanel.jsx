const SPECIES = { DOG: 'Куче', CAT: 'Котка' }

function formatAge(ageMonths) {
  const years = Math.floor(ageMonths / 12)
  const months = ageMonths % 12
  if (years === 0) return `${months} м.`
  if (months === 0) return `${years} г.`
  return `${years} г. и ${months} м.`
}

/** Right side of the form: photo and short facts about the animal the person applies for. */
export default function AnimalPanel({ animal }) {
  return (
    <aside className="flex flex-col items-center gap-4">
      <div className="flex size-40 items-center justify-center overflow-hidden rounded-full border-4 border-white/80 bg-white/40 shadow-soft lg:size-52">
        {animal?.photoUrl ? (
          <img src={animal.photoUrl} alt={animal.name} className="size-full object-cover" />
        ) : (
          <span aria-hidden="true" className="text-5xl">
            🐾
          </span>
        )}
      </div>
      <div className="w-full rounded-[32px] bg-white/60 px-6 py-5 text-center shadow-soft backdrop-blur-sm">
        <p className="text-2xl font-bold text-deep">{animal ? animal.name : 'Зареждане...'}</p>
        <div className="mt-4 border-t border-deep/15 pt-4">
          <p className="font-bold text-deep">{animal ? formatAge(animal.ageMonths) : '–'}</p>
          <p className="text-xs text-deep/70">Възраст</p>
        </div>
        <div className="mt-4 border-t border-deep/15 pt-4">
          <p className="font-bold text-deep">{animal ? SPECIES[animal.species] : '–'}</p>
          <p className="text-xs text-deep/70">Вид</p>
        </div>
      </div>
    </aside>
  )
}