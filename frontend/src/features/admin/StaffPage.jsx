import { useEffect, useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import { useAuth } from '../auth/AuthContext'
import FormError from '../auth/FormError'
import StaffForm from './StaffForm'

const PAGE_SIZE = 20

const ROLE_LABELS = { STAFF: 'Служител', ADMIN: 'Администратор', APPLICANT: 'Кандидат' }

const FILTERS = [
  ['STAFF', 'Служители'],
  ['ADMIN', 'Администратори'],
  ['APPLICANT', 'Кандидати'],
  ['', 'Всички'],
]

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

  const query = `${role}|${page}|${reload}`

  useEffect(() => {
    let current = true
    apiClient
      .get('/admin/users', { params: { role: role || undefined, page, size: PAGE_SIZE } })
      .then((response) => current && setResult({ query, data: response.data, error: null }))
      .catch((error) => current && setResult({ query, data: null, error: toFormError(error).message }))
    return () => {
      current = false
    }
  }, [role, page, query])

  const loading = result?.query !== query
  const users = result?.data?.content ?? []
  const totalPages = result?.data?.totalPages ?? 0

  function changeRole(value) {
    setRole(value)
    setPage(0)
  }

  function handleCreated(created) {
    setShowForm(false)
    setNotice(`Профилът на ${created.fullName} е създаден.`)
    setRole(created.role)
    setPage(0)
    setReload((value) => value + 1)
  }

  async function toggleActive(target) {
    setBusyId(target.id)
    setActionError(null)
    setNotice(null)
    try {
      const response = await apiClient.put(`/admin/users/${target.id}/active`, {
        active: !target.active,
      })
      const updated = response.data
      setResult((previous) => ({
        ...previous,
        data: {
          ...previous.data,
          content: previous.data.content.map((row) => (row.id === updated.id ? updated : row)),
        },
      }))
    } catch (error) {
      setActionError(toFormError(error).message)
    } finally {
      setBusyId(null)
    }
  }

  return (
    <section>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-bold">Служители</h1>
        {!showForm && (
          <button
            type="button"
            onClick={() => {
              setShowForm(true)
              setNotice(null)
            }}
            className="cursor-pointer rounded-pill bg-mint px-5 py-2 font-bold shadow-soft hover:bg-mint/70"
          >
            + Нов служител
          </button>
        )}
      </div>

      {showForm && <StaffForm onCreated={handleCreated} onCancel={() => setShowForm(false)} />}

      {notice && (
        <p role="status" className="mb-4 rounded-pill bg-mint px-5 py-2 text-center font-bold">
          {notice}
        </p>
      )}
      <FormError message={actionError} />

      <div role="group" aria-label="Роля" className="mb-4 flex flex-wrap gap-2">
        {FILTERS.map(([value, label]) => (
          <button
            key={value}
            type="button"
            aria-pressed={role === value}
            onClick={() => changeRole(value)}
            className={`cursor-pointer rounded-pill px-4 py-1.5 text-sm font-bold transition ${
              role === value ? 'bg-ink text-white' : 'bg-glass hover:bg-mint'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {result?.error && !loading && <FormError message={result.error} />}

      <div className="overflow-x-auto rounded-3xl bg-white shadow-soft">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-glass">
            <tr>
              <th className="px-4 py-3">Име</th>
              <th className="px-4 py-3">Имейл</th>
              <th className="px-4 py-3">Роля</th>
              <th className="px-4 py-3">Статус</th>
              <th className="px-4 py-3">
                <span className="sr-only">Действие</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {loading && (
              <tr>
                <td colSpan={5} className="px-4 py-6 text-center">
                  Зареждане…
                </td>
              </tr>
            )}
            {!loading && users.length === 0 && !result?.error && (
              <tr>
                <td colSpan={5} className="px-4 py-6 text-center">
                  Няма потребители.
                </td>
              </tr>
            )}
            {!loading &&
              users.map((row) => (
                <tr key={row.id} className="border-t border-ink/10">
                  <td className="px-4 py-3 font-bold">{row.fullName}</td>
                  <td className="px-4 py-3">{row.email}</td>
                  <td className="px-4 py-3">{ROLE_LABELS[row.role] ?? row.role}</td>
                  <td className="px-4 py-3">
                    <span className={row.active ? 'text-leaf' : 'text-danger'}>
                      {row.active ? 'Активен' : 'Деактивиран'}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right">
                    {row.id === user.id ? (
                      <span className="text-ink/60">Вие</span>
                    ) : (
                      <button
                        type="button"
                        disabled={busyId === row.id}
                        onClick={() => toggleActive(row)}
                        className="cursor-pointer font-bold underline disabled:cursor-wait disabled:opacity-60"
                      >
                        {row.active ? 'Деактивирай' : 'Активирай'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>

      {totalPages > 1 && (
        <nav aria-label="Страници" className="mt-4 flex items-center justify-center gap-4">
          <button
            type="button"
            disabled={page === 0}
            onClick={() => setPage(page - 1)}
            className="cursor-pointer font-bold underline disabled:cursor-default disabled:no-underline disabled:opacity-40"
          >
            Назад
          </button>
          <span>
            {page + 1} / {totalPages}
          </span>
          <button
            type="button"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage(page + 1)}
            className="cursor-pointer font-bold underline disabled:cursor-default disabled:no-underline disabled:opacity-40"
          >
            Напред
          </button>
        </nav>
      )}
    </section>
  )
}
