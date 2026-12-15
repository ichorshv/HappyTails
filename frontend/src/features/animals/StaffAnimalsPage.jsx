import { useEffect, useState } from 'react'
import { Link, useLocation, useSearchParams } from 'react-router-dom'
import { toFormError } from '../../shared/apiClient'
import FormError from '../auth/FormError'
import { CTA, GLASS, SMALL_BUTTON } from '../admin/styles'
import AnimalIcon from './AnimalIcon'
import StaffStatusBadge from './StaffStatusBadge'
import { fetchStaffAnimals } from './api'
import { SIZE, SPECIES, formatAge } from './labels'

const FILTERS = [
  ['', 'Всички'],
  ['DRAFT', 'Чернови'],
  ['AVAILABLE', 'Свободни'],
  ['RESERVED', 'Резервирани'],
  ['ADOPTED', 'Осиновени'],
]

/** Small round photo of the animal, or its icon when it has no photo yet. */
function Thumb({ animal }) {
  return animal.photoUrl ? (
    <img
      src={animal.photoUrl}
      alt=""
      className="size-12 shrink-0 rounded-2xl object-cover shadow-sm"
    />
  ) : (
    <span
      aria-hidden="true"
      className="flex size-12 shrink-0 items-center justify-center rounded-2xl bg-mint text-teal"
    >
      <AnimalIcon name="paw" className="size-6" />
    </span>
  )
}

function Health({ animal }) {
  return (
    <span className="text-ink/70">
      {animal.vaccinated ? 'Ваксиниран' : 'Без ваксини'} ·{' '}
      {animal.neutered ? 'кастриран' : 'некастриран'}
    </span>
  )
}

/** Animals in the admin panel (staff and admin): all statuses, a filter and a link to edit. */
export default function StaffAnimalsPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') ?? ''
  const page = Number(params.get('page') ?? 0)
  // A message from the form, e.g. "Мира е публикувана." after a save
  const location = useLocation()
  const [notice, setNotice] = useState(location.state?.notice ?? null)
  const [retry, setRetry] = useState(0)
  // The list together with the query it was loaded for, so a new query shows "Зареждане…"
  const [result, setResult] = useState(null)

  const query = `${status}|${page}|${retry}`

  useEffect(() => {
    let current = true
    fetchStaffAnimals(status, page)
      .then((data) => current && setResult({ query, data, error: null }))
      .catch((error) => current && setResult({ query, data: null, error: toFormError(error) }))
    return () => {
      current = false
    }
  }, [status, page, query])

  const loading = result?.query !== query
  const animals = result?.data?.content ?? []
  const total = result?.data?.totalElements ?? 0
  const totalPages = result?.data?.totalPages ?? 0
  const empty = !loading && !result?.error && animals.length === 0

  function show(nextStatus, nextPage) {
    const next = new URLSearchParams()
    if (nextStatus) next.set('status', nextStatus)
    if (nextPage > 0) next.set('page', String(nextPage))
    setParams(next)
  }

  return (
    <section className="font-sans">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-bold sm:text-4xl">Животни</h1>
          <p className="mt-1 text-ink/70">
            Новите животни са чернови, докато не ги публикувате в каталога.
          </p>
        </div>
        <Link to="/admin/animals/new" className={CTA}>
          + Добави животно
        </Link>
      </div>

      {notice && (
        <p
          role="status"
          className="mt-6 flex items-center justify-between gap-4 rounded-2xl border border-white/60 bg-mint/70 px-5 py-3 font-bold"
        >
          {notice}
          <button
            type="button"
            aria-label="Скрий"
            onClick={() => setNotice(null)}
            className="cursor-pointer text-xl leading-none"
          >
            ×
          </button>
        </p>
      )}

      <div className={`mt-6 overflow-hidden rounded-3xl ${GLASS}`}>
        {/* Toolbar: status filter as one segmented control, and how many there are */}
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/70 p-3">
          <div
            role="group"
            aria-label="Статус"
            className="grid w-full grid-cols-2 gap-1 rounded-3xl bg-deep/5 p-1 sm:flex sm:w-auto sm:gap-0 sm:rounded-pill"
          >
            {FILTERS.map(([value, label]) => (
              <button
                key={value}
                type="button"
                aria-pressed={status === value}
                onClick={() => show(value, 0)}
                className={`h-11 cursor-pointer rounded-pill px-4 text-sm font-bold whitespace-nowrap transition first:col-span-2 sm:h-8 sm:first:col-span-1 ${
                  status === value ? 'bg-white text-deep shadow-sm' : 'text-ink/60 hover:text-deep'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
          {!loading && !result?.error && (
            <span className="px-2 text-sm text-ink/60">Общо: {total}</span>
          )}
        </div>

        {loading && <p className="px-5 py-12 text-center text-ink/70">Зареждане…</p>}

        {!loading && result?.error && (
          <div className="p-5 text-center">
            <FormError message={result.error.message} />
            <button
              type="button"
              onClick={() => setRetry((value) => value + 1)}
              className={SMALL_BUTTON}
            >
              Опитай пак
            </button>
          </div>
        )}

        {empty && (
          <div className="px-5 py-12 text-center">
            <p className="font-bold">Тук още няма животни.</p>
            <Link to="/admin/animals/new" className="mt-2 inline-block font-bold text-leaf underline">
              Добави животно
            </Link>
          </div>
        )}

        {!loading && animals.length > 0 && (
          <>
            {/* Wide screens: a table */}
            <table className="hidden w-full text-left text-sm md:table">
              <thead>
                <tr className="text-xs tracking-wide text-ink/50 uppercase">
                  <th scope="col" className="px-5 py-3 font-bold">
                    Животно
                  </th>
                  <th scope="col" className="w-48 px-5 py-3 font-bold">
                    Възраст
                  </th>
                  <th scope="col" className="w-60 px-5 py-3 font-bold">
                    Здраве
                  </th>
                  <th scope="col" className="w-36 px-5 py-3 font-bold">
                    Статус
                  </th>
                  <th scope="col" className="w-32 px-5 py-3 text-right font-bold">
                    <span className="sr-only">Действие</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {animals.map((animal) => (
                  <tr
                    key={animal.id}
                    className="border-t border-white/70 transition hover:bg-white/40"
                  >
                    <td className="max-w-0 px-5 py-3">
                      <span className="flex min-w-0 items-center gap-3">
                        <Thumb animal={animal} />
                        <span className="min-w-0">
                          <span className="block truncate font-bold">{animal.name}</span>
                          <span className="block truncate text-ink/60">
                            {SPECIES[animal.species]} · {SIZE[animal.size]}
                          </span>
                        </span>
                      </span>
                    </td>
                    <td className="px-5 py-3 whitespace-nowrap">{formatAge(animal.ageMonths)}</td>
                    <td className="px-5 py-3">
                      <Health animal={animal} />
                    </td>
                    <td className="px-5 py-3">
                      <StaffStatusBadge status={animal.status} />
                    </td>
                    <td className="px-5 py-3 text-right">
                      <Link to={`/admin/animals/${animal.id}`} className={SMALL_BUTTON}>
                        Редактирай
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            {/* Phones: one card per animal, the whole card opens the form */}
            <ul className="md:hidden">
              {animals.map((animal) => (
                <li key={animal.id} className="border-t border-white/70 first:border-t-0">
                  <Link
                    to={`/admin/animals/${animal.id}`}
                    className="flex items-center gap-3 p-4 transition hover:bg-white/40"
                  >
                    <Thumb animal={animal} />
                    <span className="min-w-0 flex-1">
                      <span className="flex items-center justify-between gap-2">
                        <span className="truncate font-bold">{animal.name}</span>
                        <StaffStatusBadge status={animal.status} />
                      </span>
                      <span className="mt-0.5 block truncate text-sm text-ink/60">
                        {SPECIES[animal.species]} · {SIZE[animal.size]} ·{' '}
                        {formatAge(animal.ageMonths)}
                      </span>
                      <span className="block truncate text-sm">
                        <Health animal={animal} />
                      </span>
                    </span>
                  </Link>
                </li>
              ))}
            </ul>
          </>
        )}

        {totalPages > 1 && (
          <nav
            aria-label="Страници"
            className="flex items-center justify-between gap-2 border-t border-white/70 px-3 py-3 text-sm sm:gap-4 sm:px-5"
          >
            <button
              type="button"
              disabled={page === 0}
              onClick={() => show(status, page - 1)}
              className={SMALL_BUTTON}
            >
              ← Назад
            </button>
            <span className="whitespace-nowrap text-ink/60">
              Страница {page + 1} от {totalPages}
            </span>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => show(status, page + 1)}
              className={SMALL_BUTTON}
            >
              Напред →
            </button>
          </nav>
        )}
      </div>
    </section>
  )
}
