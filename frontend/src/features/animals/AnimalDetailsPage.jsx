import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import AnimalIcon from './AnimalIcon'
import PhotoGallery from './PhotoGallery'
import { fetchAnimalDetails } from './api'
import { REQUIREMENTS, SIZE, SPECIES, formatAge, yesNo } from './labels'

const CARD = 'rounded-[28px] border border-white/70 bg-white/85 p-5 shadow-soft md:p-7'

/** One small fact next to the photo: icon, label, value. */
function FactTile({ icon, label, value }) {
  return (
    <div className="flex items-center gap-3 rounded-[20px] bg-white/90 p-3 shadow-sm md:flex-col md:items-start md:gap-2 md:p-4">
      <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-mint text-teal">
        <AnimalIcon name={icon} className="size-5" />
      </span>
      <span className="min-w-0">
        <span className="block font-sans text-xs text-deep/60">{label}</span>
        <span className="block font-sans text-base font-bold text-deep">{value}</span>
      </span>
    </div>
  )
}

/** One row of the medical status: green tick for "yes", coral clock for "no". */
function MedicalRow({ label, value }) {
  return (
    <li className="flex items-center gap-3 py-2">
      <span className={`flex size-8 shrink-0 items-center justify-center rounded-full ${value ? 'bg-mint text-leaf' : 'bg-coral/15 text-coral'}`}>
        <AnimalIcon name={value ? 'check' : 'clock'} className="size-4" />
      </span>
      <span className="flex-1 font-sans text-lg text-deep">{label}</span>
      <span className={`font-sans text-lg font-bold ${value ? 'text-leaf' : 'text-coral'}`}>{yesNo(value)}</span>
    </li>
  )
}

function BackLink() {
  return (
    <Link to="/animals" className="inline-flex min-h-11 items-center gap-1 self-start font-sans text-base font-bold text-deep hover:text-teal">
      <AnimalIcon name="chevron-left" className="size-5" />
      Всички животни
    </Link>
  )
}

/** Public page of one animal: /animals/{id}. Drafts and unknown ids show "not found". */
export default function AnimalDetailsPage() {
  const { id } = useParams()
  // The answer remembers for which id it was loaded; another id means "loading"
  const [result, setResult] = useState({ id: null, status: 'loading', animal: null })

  useEffect(() => {
    let active = true
    fetchAnimalDetails(id)
      .then((animal) => active && setResult({ id, status: 'ready', animal }))
      .catch((error) => {
        if (!active) return
        const notFound = error?.response?.status === 404 || error?.response?.status === 400
        setResult({ id, status: notFound ? 'not-found' : 'error', animal: null })
      })
    return () => {
      active = false
    }
  }, [id])

  const state = result.id === id ? result : { status: 'loading', animal: null }

  if (state.status === 'loading') {
    return (
      <div aria-busy="true" className="flex flex-col gap-6 pt-4 pb-16">
        <BackLink />
        <div className="h-[420px] animate-pulse rounded-[32px] bg-white/60" />
        <div className="h-48 animate-pulse rounded-[28px] bg-white/60" />
      </div>
    )
  }

  if (state.status !== 'ready') {
    return (
      <div className="flex flex-col gap-6 pt-4 pb-16">
        <BackLink />
        <div role="alert" className={`${CARD} flex flex-col items-center gap-4 text-center`}>
          <p className="text-2xl font-bold text-deep">
            {state.status === 'not-found' ? 'Животното не е намерено.' : 'Страницата не можа да се зареди.'}
          </p>
          <Link to="/animals" className="flex h-11 items-center rounded-pill bg-teal px-8 font-sans font-bold text-white shadow-soft hover:bg-deep">
            Към всички животни
          </Link>
        </div>
      </div>
    )
  }

  const { animal } = state
  const facts = [
    { icon: 'paw', label: 'Вид', value: SPECIES[animal.species] },
    { icon: 'cake', label: 'Възраст', value: formatAge(animal.ageMonths) },
    { icon: 'ruler', label: 'Размер', value: SIZE[animal.size] },
    { icon: 'syringe', label: 'Ваксини', value: yesNo(animal.vaccinated) },
    { icon: 'shield', label: 'Кастрация', value: yesNo(animal.neutered) },
  ]
  const available = animal.status === 'AVAILABLE'

  return (
    <div className="flex flex-col gap-6 pt-4 pb-16 md:gap-8">
      <BackLink />

      {/* Photo and facts on a soft green glass panel, as in the design */}
      <section className="grid gap-4 rounded-[32px] border border-white/70 bg-linear-to-br from-teal/45 via-mint/70 to-white/60 p-3 shadow-soft backdrop-blur-md md:p-5 lg:grid-cols-[minmax(0,1fr)_320px] lg:gap-5">
        <PhotoGallery name={animal.name} status={animal.status} photos={animal.photos} />
        <div className="grid grid-cols-2 content-start gap-3">
          {facts.map((fact) => (
            <FactTile key={fact.label} {...fact} />
          ))}
        </div>
      </section>

      <section className="rounded-[28px] border border-white/70 bg-mint/80 p-5 shadow-soft md:p-8">
        <h2 className="text-2xl font-extrabold text-deep">Малко повече за {animal.name}:</h2>
        <p className="mt-3 font-sans text-lg leading-relaxed text-deep/90">{animal.description}</p>
      </section>

      <div className="grid gap-6 md:grid-cols-2">
        <section className={CARD}>
          <h2 className="text-2xl font-extrabold text-deep">Медицински статус</h2>
          <ul className="mt-3">
            <MedicalRow label="Ваксиниран" value={animal.vaccinated} />
            <MedicalRow label="Кастриран" value={animal.neutered} />
          </ul>
          {animal.medicalNotes && (
            <p className="mt-4 rounded-[20px] bg-glass p-4 font-sans text-base text-deep/90">{animal.medicalNotes}</p>
          )}
        </section>

        <div className="flex flex-col gap-6">
          <section className={`${CARD} flex-1`}>
            <h2 className="text-2xl font-extrabold text-deep">Изисквания към дома</h2>
            {animal.requirements.length > 0 ? (
              <ul className="mt-4 flex flex-wrap gap-2">
                {animal.requirements.map((type) => {
                  // A requirement the page does not know yet is shown by its code with a star
                  const requirement = REQUIREMENTS[type] ?? { label: type, icon: 'star' }
                  return (
                    <li key={type} className="flex items-center gap-1.5 rounded-pill border border-teal/30 bg-glass px-3 py-1.5 font-sans text-sm font-bold text-deep">
                      <AnimalIcon name={requirement.icon} className="size-4 text-teal" />
                      {requirement.label}
                    </li>
                  )
                })}
              </ul>
            ) : (
              <p className="mt-4 font-sans text-base text-deep/80">Няма специални изисквания.</p>
            )}
          </section>

          {available ? (
            <Link
              to={`/applications/new?animalId=${animal.id}`}
              className="flex min-h-16 items-center justify-center rounded-pill border border-white/70 bg-mint px-6 py-4 text-center text-lg font-extrabold text-deep shadow-soft transition hover:bg-teal hover:text-white sm:text-xl"
            >
              Кандидатствай за осиновяване
            </Link>
          ) : (
            <p className="rounded-pill bg-white/70 px-6 py-4 text-center font-sans text-base font-bold text-deep/70">
              {animal.status === 'RESERVED'
                ? `${animal.name} вече е резервиран. Разгледай другите животни.`
                : `${animal.name} вече намери своя дом.`}
            </p>
          )}
        </div>
      </div>
    </div>
  )
}
