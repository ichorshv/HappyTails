import { useCallback, useEffect, useState } from 'react'
import { Link, useOutletContext, useSearchParams } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import Modal from '../../shared/ui/Modal'
import { DANGER } from '../../shared/ui/styles'
import FormError from '../auth/FormError'
import { CTA, GLASS, SMALL_BUTTON } from '../admin/styles'
import AnimalIcon from './AnimalIcon'
import StaffStatusBadge from './StaffStatusBadge'
import { fetchAllStaffAnimals, fetchStaffAnimals, publishAnimal, unpublishAnimal } from './api'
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
const EMPTY_MESSAGES = {
  DRAFT: 'Няма чернови. Новото животно първо е чернова, докато не го публикувате.',
  AVAILABLE: 'Няма свободни животни. Публикувайте чернова, за да се появи в каталога.',
  RESERVED: 'Няма резервирани животни. Животното се резервира, когато одобрите кандидат след разходка.',
  ADOPTED: 'Няма осиновени животни. Животното се отбелязва като осиновено, след като го предадете на кандидата.',
}

export default function StaffAnimalsPage() {
  const summary = useOutletContext()
  const toast = useToast()
  const [params, setParams] = useSearchParams()
  const [queueCounts, setQueueCounts] = useState({})
  const [confirm, setConfirm] = useState(null)
  const [working, setWorking] = useState(false)
  const [actionError, setActionError] = useState(null)
  const status = params.get('status') ?? ''
  const page = Number(params.get('page') ?? 0)
  const [retry, setRetry] = useState(0)
  const [search, setSearch] = useState('')
  // The list together with the query it was loaded for, so a new query shows "Зареждане…"
  const [result, setResult] = useState(null)

  const loadQueueCounts = useCallback(() => {
    return apiClient
      .get('/staff/applications/animals')
      .then((response) =>
        setQueueCounts(Object.fromEntries(response.data.map((item) => [item.animalId, item.activeApplications]))),
      )
      .catch(() => setQueueCounts({}))
  }, [])

  useEffect(() => {
    loadQueueCounts()
  }, [loadQueueCounts])

  const term = search.trim().toLowerCase()
  const searching = term !== ''
  const query = `${status}|${searching ? 'all' : page}|${retry}`

  useEffect(() => {
    let current = true
    const request = searching ? fetchAllStaffAnimals(status) : fetchStaffAnimals(status, page)
    request
      .then((data) => current && setResult({ query, data, error: null }))
      .catch((error) => current && setResult({ query, data: null, error: toFormError(error) }))
    return () => {
      current = false
    }
  }, [status, page, searching, query])

  const loading = result?.query !== query
  const loaded = result?.data?.content ?? []
  const animals = searching ? loaded.filter((animal) => animal.name.toLowerCase().includes(term)) : loaded
  const total = searching ? animals.length : (result?.data?.totalElements ?? 0)
  const totalPages = result?.data?.totalPages ?? 0
  const empty = !loading && !result?.error && animals.length === 0

  function applyChange(updated) {
    setResult((previous) => {
      if (!previous?.data) return previous
      const stays = !status || updated.status === status
      const content = previous.data.content
        .map((animal) => (animal.id === updated.id ? { ...animal, status: updated.status } : animal))
        .filter((animal) => stays || animal.id !== updated.id)
      const removed = previous.data.content.length - content.length
      return {
        ...previous,
        data: { ...previous.data, content, totalElements: previous.data.totalElements - removed },
      }
    })
  }

  function ask(animal, action) {
    setActionError(null)
    setConfirm({ animal, action })
  }

  async function handleConfirm() {
    const { animal, action } = confirm
    setWorking(true)
    setActionError(null)
    try {
      const updated = action === 'publish' ? await publishAnimal(animal.id) : await unpublishAnimal(animal.id)
      applyChange(updated)
      setConfirm(null)
      toast.success(
        action === 'publish' ? 'Животното е публикувано' : 'Животното е скрито',
        action === 'publish'
          ? `${animal.name} вече е в каталога.`
          : `${animal.name} вече не е в каталога. Можете да го публикувате отново.`,
      )
      loadQueueCounts()
      summary?.reload?.()
    } catch (error) {
      setActionError(toFormError(error).message)
    } finally {
      setWorking(false)
    }
  }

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
          <div className="flex w-full items-center gap-3 sm:w-auto">
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Търси по име"
              aria-label="Търси животно по име"
              className="h-11 min-w-0 flex-1 rounded-pill border border-deep/15 bg-white/80 px-4 text-sm outline-none focus-visible:ring-2 focus-visible:ring-ink sm:h-8 sm:w-48 sm:flex-none"
            />
            {!loading && !result?.error && (
              <span className="shrink-0 px-2 text-sm text-ink/60">Общо: {total}</span>
            )}
          </div>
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
            <p className="mx-auto max-w-md font-bold">
              {searching
                ? `Няма животно с име „${search.trim()}“.`
                : (EMPTY_MESSAGES[status] ?? 'Тук още няма животни.')}
            </p>
            {searching ? (
              <button
                type="button"
                onClick={() => setSearch('')}
                className="mt-2 cursor-pointer font-bold text-leaf underline"
              >
                Изчисти търсенето
              </button>
            ) : (
              (!status || status === 'DRAFT') && (
                <Link to="/admin/animals/new" className="mt-2 inline-block font-bold text-leaf underline">
                  Добави животно
                </Link>
              )
            )}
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
                  <th scope="col" className="w-40 px-4 py-3 font-bold">
                    Възраст
                  </th>
                  <th scope="col" className="w-56 px-4 py-3 font-bold">
                    Здраве
                  </th>
                  <th scope="col" className="w-32 px-4 py-3 font-bold">
                    Статус
                  </th>
                  <th scope="col" className="w-24 px-4 py-3 font-bold">
                    Кандидати
                  </th>
                  <th scope="col" className="w-56 px-4 py-3 text-right font-bold">
                    <span className="sr-only">Действие</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {animals.map((animal) => (
                  <tr
                    key={animal.id}
                    className="relative cursor-pointer border-t border-white/70 transition hover:bg-white/40"
                  >
                    <td className="max-w-0 px-5 py-3">
                      <span className="flex min-w-0 items-center gap-3">
                        <Thumb animal={animal} />
                        <span className="min-w-0">
                          <Link
                            to={`/admin/animals/${animal.id}`}
                            className="block truncate font-bold after:absolute after:inset-0"
                          >
                            {animal.name}
                          </Link>
                          <span className="block truncate text-ink/60">
                            {SPECIES[animal.species]} · {SIZE[animal.size]}
                          </span>
                        </span>
                      </span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">{formatAge(animal.ageMonths)}</td>
                    <td className="px-4 py-3">
                      <Health animal={animal} />
                    </td>
                    <td className="px-4 py-3">
                      <StaffStatusBadge status={animal.status} />
                    </td>
                    <td className="px-4 py-3">
                      {queueCounts[animal.id] > 0 ? (
                        <Link
                          to={`/admin/applications?animal=${animal.id}`}
                          className="relative z-10 inline-flex min-w-8 items-center justify-center rounded-pill bg-teal/15 px-2.5 py-0.5 text-xs font-bold text-deep transition hover:bg-teal/25"
                        >
                          {queueCounts[animal.id]}
                          <span className="sr-only"> заявления в ход</span>
                        </Link>
                      ) : (
                        <span aria-hidden="true" className="text-ink/30">
                          –
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <div className="relative z-10 flex justify-end gap-2">
                        {animal.status === 'DRAFT' && (
                          <button
                            type="button"
                            onClick={() => ask(animal, 'publish')}
                            className={`${SMALL_BUTTON} border-transparent bg-linear-to-r from-leaf to-teal text-white hover:bg-transparent hover:opacity-90`}
                          >
                            Публикувай
                          </button>
                        )}
                        {animal.status === 'AVAILABLE' && (
                          <button
                            type="button"
                            disabled={queueCounts[animal.id] > 0}
                            title={
                              queueCounts[animal.id] > 0
                                ? 'Има заявления в ход. Приключете ги, за да скриете животното.'
                                : undefined
                            }
                            onClick={() => ask(animal, 'hide')}
                            className={`${SMALL_BUTTON} text-danger`}
                          >
                            Скрий
                          </button>
                        )}
                        <Link to={`/admin/animals/${animal.id}`} className={SMALL_BUTTON}>
                          Редактирай
                        </Link>
                      </div>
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

      <Modal
        open={confirm !== null}
        onClose={() => !working && setConfirm(null)}
        title={confirm?.action === 'publish' ? 'Публикуване' : 'Скриване от каталога'}
        className="max-w-[30rem]"
      >
        {confirm && (
          <>
            <p>
              {confirm.action === 'publish' ? (
                <>
                  <strong>{confirm.animal.name}</strong> ще се появи в каталога като свободно за осиновяване.
                </>
              ) : (
                <>
                  <strong>{confirm.animal.name}</strong> ще изчезне от каталога и страницата му няма да се
                  отваря. Данните и снимките остават, а животното може да се публикува отново.
                </>
              )}
            </p>
            <div className="mt-6">
              <FormError message={actionError} />
            </div>
            <div className="flex flex-wrap items-center gap-4">
              <button
                type="button"
                disabled={working}
                onClick={handleConfirm}
                className={confirm.action === 'publish' ? CTA : DANGER}
              >
                {confirm.action === 'publish'
                  ? working
                    ? 'Публикуване…'
                    : 'Публикувай'
                  : working
                    ? 'Скриване…'
                    : 'Скрий от каталога'}
              </button>
              <button
                type="button"
                disabled={working}
                onClick={() => setConfirm(null)}
                className="min-h-11 cursor-pointer px-2 font-bold underline"
              >
                Отказ
              </button>
            </div>
          </>
        )}
      </Modal>
    </section>
  )
}
