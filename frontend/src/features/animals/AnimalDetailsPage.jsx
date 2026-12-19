import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { ADOPTION_STEPS } from '../../shared/adoptionSteps'
import StatePanel from '../../shared/ui/StatePanel'
import { CARD, PRIMARY } from '../../shared/ui/styles'
import usePageTitle from '../../shared/usePageTitle'
import { useAuth } from '../auth/AuthContext'
import AnimalIcon from './AnimalIcon'
import PhotoGallery from './PhotoGallery'
import SimilarAnimals from './SimilarAnimals'
import { fetchAnimalDetails } from './api'
import { REQUIREMENTS, SEX, SIZE, SPECIES, STATUS, formatAge, yesNo } from './labels'

const PANEL = `${CARD} p-6 md:p-8`

function StatusPill({ status }) {
  return (
    <span className="inline-flex items-center gap-2 rounded-pill border border-white/70 bg-white/60 px-3.5 py-1.5 font-sans text-sm font-bold text-deep">
      <span className={`size-2.5 rounded-full ${status === 'AVAILABLE' ? 'bg-leaf' : 'bg-peach'}`} />
      {STATUS[status]}
    </span>
  )
}

function FactTile({ icon, label, value }) {
  return (
    <div className="flex flex-col items-start gap-2.5 rounded-[20px] border border-white/70 bg-glass/75 p-3.5">
      <span className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-white/80 text-teal shadow-sm">
        <AnimalIcon name={icon} className="size-5" />
      </span>
      <span className="min-w-0">
        <span className="block font-sans text-sm text-deep/60">{label}</span>
        <span className="block font-sans text-base leading-snug font-bold text-deep">{value}</span>
      </span>
    </div>
  )
}

function QueueNote({ name, queueSize, canApply }) {
  const waiting = queueSize === 1 ? '1 човек чака' : `${queueSize} души чакат`
  if (!canApply) {
    return (
      <div className="flex items-center gap-3 rounded-[20px] border border-teal/25 bg-white/55 px-4 py-3">
        <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-white/70 text-teal">
          <AnimalIcon name="users" className="size-5" />
        </span>
        <p className="font-sans text-base leading-snug text-deep/90">
          {queueSize === 0 ? (
            <strong className="font-bold text-deep">Няма чакащи за {name}.</strong>
          ) : (
            <>
              <strong className="font-bold text-deep">{waiting}</strong> на опашка за {name}.
            </>
          )}
        </p>
      </div>
    )
  }
  return (
    <div className="flex items-center gap-3 rounded-[20px] border border-teal/25 bg-white/55 px-4 py-3">
      <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-white/70 text-teal">
        <AnimalIcon name="users" className="size-5" />
      </span>
      <p className="font-sans text-base leading-snug text-deep/90">
        {queueSize === 0 ? (
          <>
            <strong className="font-bold text-deep">Няма чакащи.</strong> Ако кандидатстваш сега, ще си първи в
            опашката за {name}.
          </>
        ) : (
          <>
            <strong className="font-bold text-deep">{waiting}</strong>{' '}
            на опашка за {name}. Кандидатствай, за да заемеш място.
          </>
        )}
      </p>
    </div>
  )
}

function HealthTile({ label, value }) {
  return (
    <div className="flex flex-col items-start gap-2.5 rounded-[20px] border border-white/70 bg-glass/75 p-3.5 sm:flex-row sm:items-center sm:gap-3 sm:py-3">
      <span className={`flex size-10 shrink-0 items-center justify-center rounded-full ${value ? 'bg-white/80 text-leaf' : 'bg-white/80 text-coral'} shadow-sm`}>
        <AnimalIcon name={value ? 'check' : 'clock'} className="size-5" />
      </span>
      <span className="min-w-0">
        <span className="block font-sans text-sm text-deep/60">{label}</span>
        <span className={`block font-sans text-base font-bold ${value ? 'text-leaf' : 'text-coral'}`}>{yesNo(value)}</span>
      </span>
    </div>
  )
}

function BackLink() {
  const catalogSearch = useLocation().state?.catalogSearch ?? ''
  return (
    <Link to={`/animals${catalogSearch}`} className="inline-flex min-h-11 items-center gap-1 self-start font-sans text-base font-bold text-deep hover:text-teal">
      <AnimalIcon name="chevron-left" className="size-5" />
      Всички животни
    </Link>
  )
}

export default function AnimalDetailsPage() {
  const { id } = useParams()
  const { user } = useAuth()
  const isStaff = user?.role === 'STAFF' || user?.role === 'ADMIN'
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
  usePageTitle(state.status === 'ready' ? state.animal.name : state.status === 'not-found' ? 'Животното не е намерено' : 'Животно')

  if (state.status === 'loading') {
    return (
      <div aria-busy="true" className="flex flex-col gap-6 pt-4 pb-16">
        <BackLink />
        <div className="grid gap-6 lg:grid-cols-[minmax(0,1.3fr)_minmax(0,1fr)]">
          <div className="h-[26rem] animate-pulse rounded-[28px] bg-white/60" />
          <div className="h-[26rem] animate-pulse rounded-[28px] bg-white/60" />
        </div>
        <div className="h-48 animate-pulse rounded-[28px] bg-white/60" />
      </div>
    )
  }

  if (state.status !== 'ready') {
    return (
      <div className="flex flex-col gap-6 pt-4 pb-16">
        <BackLink />
        <StatePanel
          error
          title={state.status === 'not-found' ? 'Животното не е намерено.' : 'Страницата не можа да се зареди.'}
          actions={[{ label: 'Към всички животни', to: '/animals' }]}
        />
      </div>
    )
  }

  const { animal } = state
  const facts = [
    { icon: 'paw', label: 'Вид', value: SPECIES[animal.species] },
    ...(animal.sex ? [{ icon: animal.sex.toLowerCase(), label: 'Пол', value: SEX[animal.sex] }] : []),
    { icon: 'cake', label: 'Възраст', value: formatAge(animal.ageMonths) },
    { icon: 'ruler', label: 'Размер', value: SIZE[animal.size] },
  ]
  const available = animal.status === 'AVAILABLE'

  return (
    <div className="flex flex-col gap-6 pt-4 pb-16 md:gap-8">
      <BackLink />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-[minmax(0,1.3fr)_minmax(0,1fr)]">
        <PhotoGallery name={animal.name} photos={animal.photos} />

        <section className={`${PANEL} flex flex-col gap-6`}>
          <div className="flex flex-col items-start gap-3">
            <StatusPill status={animal.status} />
            <h1 className="text-4xl leading-tight font-bold break-words text-deep md:text-5xl">{animal.name}</h1>
          </div>

          <div className="grid grid-cols-2 gap-3">
            {facts.map((fact) => (
              <FactTile key={fact.label} {...fact} />
            ))}
          </div>

          <div className="grid grid-cols-2 gap-3">
            <HealthTile label="Ваксиниран" value={animal.vaccinated} />
            <HealthTile label="Кастриран" value={animal.neutered} />
          </div>

          <div className="mt-auto flex flex-col gap-3">
            {available && <QueueNote name={animal.name} queueSize={animal.queueSize ?? 0} canApply={!isStaff} />}
            {isStaff ? (
              <>
                <Link to={`/admin/animals/${animal.id}`} className={`${PRIMARY} h-auto min-h-14 w-full px-6 py-3 text-center text-base whitespace-normal sm:text-lg`}>
                  Редактирай в админ панела
                </Link>
                <p className="text-center font-sans text-sm text-deep/60">Служителите не подават заявления за осиновяване.</p>
              </>
            ) : available ? (
              <Link to={`/applications/new?animalId=${animal.id}`} className={`${PRIMARY} h-auto min-h-14 w-full px-6 py-3 text-center text-base whitespace-normal sm:text-lg`}>
                Кандидатствай за осиновяване
              </Link>
            ) : (
              <p className="rounded-[20px] border border-white/70 bg-glass/75 px-5 py-4 text-center font-sans text-base font-bold text-deep/80">
                {animal.status === 'RESERVED'
                  ? `${animal.name} вече е резервиран. Разгледай другите животни.`
                  : `${animal.name} вече намери своя дом.`}
              </p>
            )}
          </div>
        </section>
      </div>

      <section className={`${PANEL} grid grid-cols-1 gap-8 md:grid-cols-[minmax(0,1.4fr)_minmax(0,1fr)] md:gap-12`}>
        <div>
          <h2 className="text-2xl font-bold text-deep">Малко повече за {animal.name}</h2>
          <p className="mt-3 font-sans text-lg leading-relaxed whitespace-pre-line text-deep/90">{animal.description}</p>
          {animal.medicalNotes && (
            <div className="mt-6 flex items-start gap-3 rounded-[20px] border border-white/70 bg-glass/75 p-4">
              <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-white/80 text-teal shadow-sm">
                <AnimalIcon name="shield" className="size-5" />
              </span>
              <div className="min-w-0 font-sans">
                <h3 className="text-sm font-bold text-deep/60">Медицинска бележка</h3>
                <p className="mt-0.5 text-base text-deep/90">{animal.medicalNotes}</p>
              </div>
            </div>
          )}
        </div>

        <div className="md:border-l md:border-deep/10 md:pl-12">
          <h2 className="text-2xl font-bold text-deep">Изисквания към дома</h2>
          {animal.requirements.length > 0 ? (
            <ul className="mt-4 flex flex-wrap gap-2">
              {animal.requirements.map((type) => {
                const requirement = REQUIREMENTS[type] ?? { label: type, icon: 'star' }
                return (
                  <li key={type} className="flex items-center gap-1.5 rounded-pill border border-teal/30 bg-glass/75 px-3.5 py-2 font-sans text-sm font-bold text-deep">
                    <AnimalIcon name={requirement.icon} className="size-4 text-teal" />
                    {requirement.label}
                  </li>
                )
              })}
            </ul>
          ) : (
            <p className="mt-3 font-sans text-base text-deep/80">Няма специални изисквания.</p>
          )}
        </div>
      </section>

      <section aria-labelledby="steps-title" className={PANEL}>
        <h2 id="steps-title" className="text-2xl font-bold text-deep">
          Как става осиновяването
        </h2>
        <ol className="mt-6 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-5">
          {ADOPTION_STEPS.slice(1).map(({ title, text }, index) => (
            <li key={title} className="flex gap-4 lg:flex-col lg:gap-3">
              <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-linear-to-br from-leaf to-teal font-sans text-base font-bold text-white">
                {index + 1}
              </span>
              <div>
                <h3 className="text-lg font-bold text-deep">{title}</h3>
                <p className="mt-1 font-sans text-base leading-snug text-deep/80">{text}</p>
              </div>
            </li>
          ))}
        </ol>
      </section>

      <SimilarAnimals animal={animal} />
    </div>
  )
}
