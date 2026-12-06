import { useEffect, useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import Modal from '../../shared/ui/Modal'
import { useAuth } from '../auth/AuthContext'
import FormError from '../auth/FormError'
import StaffForm from './StaffForm'
import { CTA, GLASS, SMALL_BUTTON, initials } from './styles'

const PAGE_SIZE = 20

const ROLE_LABELS = {
  STAFF: 'Служител',
  ADMIN: 'Администратор',
  APPLICANT: 'Кандидат',
}

const FILTERS = [
  ['STAFF', 'Служители'],
  ['ADMIN', 'Администратори'],
  ['APPLICANT', 'Кандидати'],
  ['', 'Всички'],
]

function StatusBadge({ active }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-pill px-2.5 py-0.5 text-xs font-bold ${
        active ? 'bg-mint text-deep' : 'bg-danger/10 text-danger'
      }`}
    >
      <span
        aria-hidden="true"
        className={`size-1.5 rounded-full ${active ? 'bg-leaf' : 'bg-danger'}`}
      />
      {active ? 'Активен' : 'Деактивиран'}
    </span>
  )
}

function Person({ row, isMe }) {
  return (
    <span className="flex min-w-0 items-center gap-3">
      <span
        aria-hidden="true"
        className={`flex size-9 shrink-0 items-center justify-center rounded-full text-xs font-bold ${
          row.active ? 'bg-deep/10 text-deep' : 'bg-ink/5 text-ink/40'
        }`}
      >
        {initials(row.fullName)}
      </span>
      <span className="min-w-0">
        <span className="flex items-center gap-2 font-bold">
          <span className="truncate">{row.fullName}</span>
          {isMe && (
            <span className="shrink-0 rounded-pill bg-deep/10 px-2 py-0.5 text-[11px]">вие</span>
          )}
        </span>
        <span className="block truncate text-ink/60">{row.email}</span>
      </span>
    </span>
  )
}

/** Staff accounts (admin only): list by role, create, activate and deactivate. */
export default function StaffPage() {
  const { user } = useAuth()
  const [role, setRole] = useState('STAFF')
  const [page, setPage] = useState(0)
  const [reload, setReload] = useState(0)
  // The list together with the query it was loaded for, so a new query shows "Зареждане…"
  const [result, setResult] = useState(null)
  const [showForm, setShowForm] = useState(false)
  const [notice, setNotice] = useState(null)
  const [actionError, setActionError] = useState(null)
  const [busyId, setBusyId] = useState(null)
  const [confirming, setConfirming] = useState(null)

  const query = `${role}|${page}|${reload}`

  useEffect(() => {
    let current = true
    apiClient
      .get('/admin/users', {
        params: { role: role || undefined, page, size: PAGE_SIZE },
      })
      .then((response) => current && setResult({ query, data: response.data, error: null }))
      .catch(
        (error) => current && setResult({ query, data: null, error: toFormError(error).message }),
      )
    return () => {
      current = false
    }
  }, [role, page, query])

  const loading = result?.query !== query
  const users = result?.data?.content ?? []
  const total = result?.data?.totalElements ?? 0
  const totalPages = result?.data?.totalPages ?? 0
  const empty = !loading && !result?.error && users.length === 0

  function changeRole(value) {
    setRole(value)
    setPage(0)
  }

  function openForm() {
    setShowForm(true)
    setNotice(null)
  }

  function handleCreated(created) {
    setShowForm(false)
    setNotice(`Профилът на ${created.fullName} е създаден.`)
    setRole(created.role)
    setPage(0)
    setReload((value) => value + 1)
  }

  async function setActive(target, active) {
    setConfirming(null)
    setBusyId(target.id)
    setActionError(null)
    setNotice(null)
    try {
      const response = await apiClient.put(`/admin/users/${target.id}/active`, {
        active,
      })
      const updated = response.data
      setResult((previous) => ({
        ...previous,
        data: {
          ...previous.data,
          content: previous.data.content.map((row) => (row.id === updated.id ? updated : row)),
        },
      }))
      setNotice(`${updated.fullName} е ${updated.active ? 'активиран' : 'деактивиран'}.`)
    } catch (error) {
      setActionError(toFormError(error).message)
    } finally {
      setBusyId(null)
    }
  }

  // Deactivating locks a person out, so it asks first; activating does not
  function action(row) {
    if (row.id === user.id) return null
    return (
      <button
        type="button"
        disabled={busyId === row.id}
        onClick={() => (row.active ? setConfirming(row) : setActive(row, true))}
        className={`${SMALL_BUTTON} ${row.active ? 'text-danger' : 'text-leaf'}`}
      >
        {busyId === row.id ? '…' : row.active ? 'Деактивирай' : 'Активирай'}
      </button>
    )
  }

  return (
    <section className="font-sans">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-bold sm:text-4xl">Служители</h1>
          <p className="mt-1 text-ink/70">
            Профили на служители и администратори. Деактивираният не може да влиза.
          </p>
        </div>
        <button type="button" onClick={openForm} className={CTA}>
          + Добави служител
        </button>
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
      {actionError && (
        <div className="mt-6">
          <FormError message={actionError} />
        </div>
      )}

      <div className={`mt-6 overflow-hidden rounded-3xl ${GLASS}`}>
        {/* Toolbar: role filter as one segmented control, and how many there are */}
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/70 p-3">
          <div
            role="group"
            aria-label="Роля"
            className="grid w-full grid-cols-2 gap-1 rounded-3xl bg-deep/5 p-1 sm:flex sm:w-auto sm:gap-0 sm:rounded-pill"
          >
            {FILTERS.map(([value, label]) => (
              <button
                key={value}
                type="button"
                aria-pressed={role === value}
                onClick={() => changeRole(value)}
                className={`h-11 cursor-pointer rounded-pill px-4 text-sm font-bold whitespace-nowrap transition sm:h-8 ${
                  role === value ? 'bg-white text-deep shadow-sm' : 'text-ink/60 hover:text-deep'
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
          <div className="p-5">
            <FormError message={result.error} />
          </div>
        )}

        {empty && (
          <div className="px-5 py-12 text-center">
            <p className="font-bold">Тук още няма никого.</p>
            {role !== 'APPLICANT' && (
              <button
                type="button"
                onClick={openForm}
                className="mt-2 cursor-pointer font-bold text-leaf underline"
              >
                Добави служител
              </button>
            )}
          </div>
        )}

        {!loading && users.length > 0 && (
          <>
            {/* Wide screens: a table */}
            <table className="hidden w-full text-left text-sm md:table">
              <thead>
                <tr className="text-xs tracking-wide text-ink/50 uppercase">
                  <th scope="col" className="px-5 py-3 font-bold">
                    Човек
                  </th>
                  <th scope="col" className="w-40 px-5 py-3 font-bold">
                    Роля
                  </th>
                  <th scope="col" className="w-40 px-5 py-3 font-bold">
                    Статус
                  </th>
                  <th scope="col" className="w-40 px-5 py-3 text-right font-bold">
                    <span className="sr-only">Действие</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {users.map((row) => (
                  <tr
                    key={row.id}
                    className="border-t border-white/70 transition hover:bg-white/40"
                  >
                    <td className="max-w-0 px-5 py-3">
                      <Person row={row} isMe={row.id === user.id} />
                    </td>
                    <td className="px-5 py-3">{ROLE_LABELS[row.role] ?? row.role}</td>
                    <td className="px-5 py-3">
                      <StatusBadge active={row.active} />
                    </td>
                    <td className="px-5 py-3 text-right">{action(row)}</td>
                  </tr>
                ))}
              </tbody>
            </table>

            {/* Phones: one card per person */}
            <ul className="md:hidden">
              {users.map((row) => (
                <li key={row.id} className="border-t border-white/70 p-4 first:border-t-0">
                  <Person row={row} isMe={row.id === user.id} />
                  <div className="mt-3 flex items-center justify-between gap-2 pl-12 text-sm">
                    <span className="flex flex-wrap items-center gap-2">
                      <span className="text-ink/70">{ROLE_LABELS[row.role] ?? row.role}</span>
                      <StatusBadge active={row.active} />
                    </span>
                    {action(row)}
                  </div>
                </li>
              ))}
            </ul>
          </>
        )}

        {totalPages > 1 && (
          <nav
            aria-label="Страници"
            className="flex items-center justify-between gap-4 border-t border-white/70 px-5 py-3 text-sm"
          >
            <button
              type="button"
              disabled={page === 0}
              onClick={() => setPage(page - 1)}
              className={SMALL_BUTTON}
            >
              ← Назад
            </button>
            <span className="text-ink/60">
              Страница {page + 1} от {totalPages}
            </span>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage(page + 1)}
              className={SMALL_BUTTON}
            >
              Напред →
            </button>
          </nav>
        )}
      </div>

      <Modal
        open={showForm}
        onClose={() => setShowForm(false)}
        title="Нов служител"
        className="max-w-[480px]"
      >
        {showForm && <StaffForm onCreated={handleCreated} onCancel={() => setShowForm(false)} />}
      </Modal>

      <Modal
        open={confirming !== null}
        onClose={() => setConfirming(null)}
        title="Деактивиране"
        className="max-w-[480px]"
      >
        {confirming && (
          <>
            <p>
              <strong>{confirming.fullName}</strong> ще бъде изхвърлен от системата веднага и няма
              да може да влиза, докато не го активирате отново.
            </p>
            <div className="mt-8 flex flex-wrap items-center gap-4">
              <button
                type="button"
                onClick={() => setActive(confirming, false)}
                className="inline-flex h-11 cursor-pointer items-center rounded-pill bg-danger px-7 font-bold text-white shadow-soft transition hover:bg-danger/90"
              >
                Деактивирай
              </button>
              <button
                type="button"
                onClick={() => setConfirming(null)}
                className="cursor-pointer font-bold underline"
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
