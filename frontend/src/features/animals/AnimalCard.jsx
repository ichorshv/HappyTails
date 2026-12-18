import { Link, useLocation } from 'react-router-dom'
import { PRIMARY } from '../../shared/ui/styles'
import AnimalIcon from './AnimalIcon'
import { SIZE, SPECIES, formatAge } from './labels'

const CHIP =
  'inline-flex items-center gap-1.5 rounded-2xl bg-mint/70 px-2.5 py-1 text-center text-xs leading-tight font-bold text-deep sm:text-sm'

/** One animal in the catalog: round photo, species, age and size, and a button to adopt. The card opens the details; the button opens the application. */
export default function AnimalCard({ animal }) {
  const { pathname, search } = useLocation()
  const catalogSearch = pathname === '/animals' ? search : ''

  return (
    <article className="group relative flex h-full flex-col items-center gap-4 rounded-[28px] border border-white/70 bg-linear-to-b from-white/70 via-glass/90 p-3 pt-5 shadow-soft backdrop-blur-md transition duration-300 hover:-translate-y-1.5 hover:shadow-[0_22px_44px_-18px_rgb(1_55_64/0.4)] sm:p-4 sm:pt-6">
      <div className="relative">
        <div className="relative flex size-28 shrink-0 items-center justify-center overflow-hidden rounded-full border-4 border-white bg-linear-to-br from-mint to-glass shadow-soft sm:size-40">
          {animal.photoUrl ? (
            <img
              src={animal.photoUrl}
              alt={animal.name}
              loading="lazy"
              className="size-full object-cover transition duration-500 group-hover:scale-110"
            />
          ) : (
            <AnimalIcon name="paw" className="size-12 text-teal/30" />
          )}
        </div>
        <span className="absolute -right-2 bottom-1 inline-flex items-center gap-1 rounded-pill border border-white bg-white/90 px-2.5 py-1 font-sans text-xs font-bold text-deep shadow-soft sm:bottom-2">
          <AnimalIcon name="paw" className="size-3.5 text-teal" />
          {SPECIES[animal.species]}
        </span>
      </div>

      <div className="flex w-full flex-1 flex-col rounded-[20px] bg-white/85 px-3 py-3 text-center sm:px-4">
        <h2 className="text-lg leading-tight font-bold break-words text-deep sm:text-2xl">
          <Link
            to={`/animals/${animal.id}`}
            state={{ catalogSearch }}
            className="after:absolute after:inset-0 after:rounded-[28px] focus-visible:after:outline-2 focus-visible:after:outline-offset-2 focus-visible:after:outline-teal"
          >
            {animal.name}
          </Link>
        </h2>
        <ul className="mt-3 flex flex-wrap justify-center gap-1.5 font-sans">
          <li className={CHIP}>
            <AnimalIcon name="cake" className="size-3.5 shrink-0 text-teal" />
            {formatAge(animal.ageMonths)}
          </li>
          <li className={CHIP}>
            <AnimalIcon name="ruler" className="size-3.5 shrink-0 text-teal" />
            {SIZE[animal.size]}
          </li>
        </ul>
        {(animal.vaccinated || animal.neutered) && (
          <p className="mt-3 flex flex-wrap justify-center gap-x-3 gap-y-1 font-sans text-xs font-semibold text-deep/70">
            {animal.vaccinated && (
              <span className="inline-flex items-center gap-1">
                <AnimalIcon name="check" className="size-3.5 text-leaf" />
                Ваксиниран
              </span>
            )}
            {animal.neutered && (
              <span className="inline-flex items-center gap-1">
                <AnimalIcon name="check" className="size-3.5 text-leaf" />
                Кастриран
              </span>
            )}
          </p>
        )}
        <div className="mt-auto pt-4">
          <Link
            to={`/applications/new?animalId=${animal.id}`}
            aria-label={`Осинови ${animal.name}`}
            className={`${PRIMARY} relative z-10 w-full gap-2`}
          >
            Осинови
            <span aria-hidden="true" className="transition-transform duration-200 group-hover:translate-x-1">
              →
            </span>
          </Link>
        </div>
      </div>
    </article>
  )
}
