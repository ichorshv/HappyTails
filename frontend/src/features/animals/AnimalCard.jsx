import { Link, useLocation } from 'react-router-dom'
import { PRIMARY } from '../../shared/ui/styles'
import AnimalIcon from './AnimalIcon'
import { SEX, SIZE, formatAge } from './labels'

const CHIP =
  'inline-flex items-center gap-1.5 rounded-2xl bg-mint/70 px-2.5 py-1 text-center text-xs leading-tight font-bold text-deep sm:text-sm'

export default function AnimalCard({ animal }) {
  const { pathname, search } = useLocation()
  const catalogSearch = pathname === '/animals' ? search : ''

  return (
    <article className="group relative flex h-full flex-col items-center gap-4 rounded-[28px] border border-white/70 bg-linear-to-b from-white/60 via-glass/70 p-3 pt-5 shadow-soft backdrop-blur-xl backdrop-saturate-150 transition duration-300 hover:-translate-y-1.5 hover:shadow-[0_22px_44px_-18px_rgb(1_55_64/0.4)] sm:p-4 sm:pt-6">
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
      </div>

      <div className="flex w-full flex-1 flex-col rounded-[20px] border border-white/60 bg-white/55 px-3 py-3 text-center sm:px-4">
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
          {animal.sex && (
            <li className={CHIP}>
              <AnimalIcon name={animal.sex.toLowerCase()} className="size-3.5 shrink-0 text-teal" />
              {SEX[animal.sex]}
            </li>
          )}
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
            to={`/animals/${animal.id}`}
            state={{ catalogSearch }}
            aria-label={`Научи повече за ${animal.name}`}
            className={`${PRIMARY} relative z-10 w-full gap-2 px-1! text-sm! sm:px-8! sm:text-base!`}
          >
            Научи повече
            <span aria-hidden="true" className="hidden transition-transform duration-200 group-hover:translate-x-1 sm:inline">
              →
            </span>
          </Link>
        </div>
      </div>
    </article>
  )
}
