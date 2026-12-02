import { Link } from 'react-router-dom'
import AnimalIcon from './AnimalIcon'
import { SIZE, SPECIES, formatAge } from './labels'

/** One animal in the catalog: round photo, name, age and size. The whole card opens the details. */
export default function AnimalCard({ animal }) {
  return (
    <Link
      to={`/animals/${animal.id}`}
      className="group flex h-full flex-col items-center gap-4 rounded-[28px] border border-white/70 bg-linear-to-b from-white/70 via-glass/70 to-peach/50 p-3 pt-5 shadow-soft backdrop-blur-md transition hover:-translate-y-1 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal sm:p-4 sm:pt-6"
    >
      <div className="flex size-28 shrink-0 items-center justify-center overflow-hidden rounded-full border-4 border-white bg-linear-to-br from-mint to-peach/40 shadow-soft sm:size-40">
        {animal.photoUrl ? (
          <img
            src={animal.photoUrl}
            alt={animal.name}
            loading="lazy"
            className="size-full object-cover transition duration-300 group-hover:scale-105"
          />
        ) : (
          <AnimalIcon name="paw" className="size-12 text-teal/30" />
        )}
      </div>

      <div className="flex w-full flex-1 flex-col rounded-[20px] bg-white/85 px-3 py-3 text-center sm:px-4">
        <h2 className="text-lg leading-tight font-extrabold break-words text-deep sm:text-2xl">{animal.name}</h2>
        <p className="font-sans text-xs font-bold tracking-wider text-teal uppercase">
          {SPECIES[animal.species]}
        </p>
        <dl className="mt-2 flex flex-col font-sans">
          <div className="border-t border-deep/10 py-2">
            <dd className="text-sm font-bold text-deep sm:text-base">{formatAge(animal.ageMonths)}</dd>
            <dt className="text-xs text-deep/60">Възраст</dt>
          </div>
          <div className="border-t border-deep/10 pt-2">
            <dd className="text-sm font-bold text-deep sm:text-base">{SIZE[animal.size]}</dd>
            <dt className="text-xs text-deep/60">Размер</dt>
          </div>
        </dl>
      </div>
    </Link>
  )
}