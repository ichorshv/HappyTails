import { useCallback, useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import Modal from '../../shared/ui/Modal'
import FormError from '../auth/FormError'
import { GLASS, SMALL_BUTTON, initials } from '../admin/styles'
import ApplicationDetailsModal from './ApplicationDetailsModal'

const STATUS = {
  SUBMITTED: ['Подадено', 'bg-deep/10 text-deep'],
  WAITING: ['Чака', 'bg-deep/10 text-deep'],
  YOUR_TURN: ['На ред', 'bg-peach/25 text-deep'],
  WALK_SCHEDULED: ['Има разходка', 'bg-peach/25 text-deep'],
  APPROVED: ['Одобрено', 'bg-mint text-deep'],
  COMPLETED: ['Осиновено', 'bg-mint text-deep'],
  REJECTED: ['Отказано', 'bg-danger/10 text-danger'],
  WITHDRAWN: ['Оттеглено', 'bg-ink/5 text-ink/60'],
  EXPIRED: ['Изтекло', 'bg-ink/5 text-ink/60'],
}

const SPECIES = { DOG: 'Куче', CAT: 'Котка' }

const DATE = new Intl.DateTimeFormat('bg-BG', { day: 'numeric', month: 'short' })
const DATE_TIME = new Intl.DateTimeFormat('bg-BG', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
})

/** What each decision asks before it runs, and what it says when it is done. */
const DECISIONS = {
  APPROVE: {
    title: 'Одобряване',
    button: 'Одобри',
    text: 'Животното става „Резервирано“. Останалите в опашката чакат, докато осиновяването приключи.',
    done: (name) => `Заявлението на ${name} е одобрено.`,
    send: (id) => apiClient.post(`/staff/applications/${id}/decision`, { decision: 'APPROVE' }),
  },
  REJECT: {
    title: 'Отказ',
    button: 'Откажи',
    text: 'Кандидатът ще види причината. Опашката продължава със следващия.',
    done: (name) => `Заявлението на ${name} е отказано.`,
    send: (id, reason) =>
      apiClient.post(`/staff/applications/${id}/decision`, { decision: 'REJECT', reason }),
  },
  COMPLETE: {
    title: 'Приключване',
    button: 'Приключи',
    text: 'Осиновяването е станало: заявлението е „Приключено“, а животното – „Осиновено“.',
    done: (name) => `Осиновяването от ${name} е приключено.`,
    send: (id) => apiClient.post(`/staff/applications/${id}/complete`),
  },
}

const REASON_MAX = 500

function StatusBadge({ status }) {
  const [label, colors] = STATUS[status] ?? [status, 'bg-ink/5']
  return (
    <span className={`rounded-pill px-2.5 py-0.5 text-xs font-bold whitespace-nowrap ${colors}`}>
      {label}
    </span>
  )
}

/** One application: place, applicant, details and the buttons the status allows. */
function ApplicationRow({ row, onAction, onView }) {
  const name = row.applicantName ?? `Кандидат №${row.applicantId}`
  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-3 border-t border-white/70 px-5 py-4 first:border-t-0">
      <span
        aria-label={row.position ? `${row.position}-ви в опашката` : undefined}
        className={`flex size-9 shrink-0 items-center justify-center rounded-full text-sm font-bold ${
          row.position === 1 ? 'bg-deep text-white' : 'bg-deep/10 text-deep'
        }`}
      >
        {row.position ?? initials(name)}
      </span>

      <div className="min-w-0 flex-1 basis-48">
        <p className="flex flex-wrap items-center gap-2 font-bold">
          <span className="truncate">{name}</span>
          <StatusBadge status={row.status} />
        </p>
        <p className="mt-0.5 text-sm text-ink/60">
          {[
            row.applicantEmail,
            row.city,
            row.distanceKm != null && `${row.distanceKm.toFixed(1)} км`,
            `подадено ${DATE.format(new Date(row.submittedAt))}`,
          ]
            .filter(Boolean)
            .join(' · ')}
        </p>
        {row.turnDeadline && row.status === 'YOUR_TURN' && (
          <p className="mt-0.5 text-sm font-bold text-deep">
            Има време за разходка до {DATE_TIME.format(new Date(row.turnDeadline))}
          </p>
        )}
        {row.rejectionReason && (
          <p className="mt-0.5 text-sm text-danger">Причина: {row.rejectionReason}</p>
        )}
      </div>

      <div className="flex gap-2">
        <button type="button" onClick={() => onView(row.id)} className={SMALL_BUTTON}>
          Преглед
        </button>
        {row.actions.map((action) => (
          <button
            key={action}
            type="button"
            onClick={() => onAction(row, action)}
            className={`${SMALL_BUTTON} ${
              action === 'REJECT'
                ? 'text-danger'
                : 'border-transparent bg-linear-to-r from-leaf to-teal text-white hover:opacity-90'
            }`}
          >
            {DECISIONS[action].button}
          </button>
        ))}
      </div>
    </li>
  )
}

/**
 * Applications screen of the admin panel (STAFF and ADMIN): animals with a queue on the left,
 * the queue of the chosen one on the right, with approve, reject and complete. The backend says
 * which of them each application allows, so the buttons follow the same rules as the decisions.
 */
export default function StaffQueuePage() {
  const [params, setParams] = useSearchParams()
  const [animals, setAnimals] = useState(null)
  const [animalsError, setAnimalsError] = useState(null)
  const [queue, setQueue] = useState(null)
  const [queueError, setQueueError] = useState(null)
  const [showHistory, setShowHistory] = useState(false)
  const [notice, setNotice] = useState(null)
  // { row, action } while a decision waits for confirmation
  const [pending, setPending] = useState(null)
  const [reason, setReason] = useState('')
  const [reasonError, setReasonError] = useState(null)
  const [sending, setSending] = useState(false)
  const [decisionError, setDecisionError] = useState(null)
  // Id of the application whose details window is open
  const [viewingId, setViewingId] = useState(null)

  const selectedId = Number(params.get('animal')) || animals?.[0]?.animalId || null
  const selected = animals?.find((animal) => animal.animalId === selectedId)

  const loadAnimals = useCallback(() => {
    return apiClient
      .get('/staff/applications/animals')
      .then((response) => {
        setAnimals(response.data)
        setAnimalsError(null)
      })
      .catch((error) => setAnimalsError(toFormError(error).message))
  }, [])

  const loadQueue = useCallback((animalId) => {
    return apiClient
      .get('/staff/applications', { params: { animalId } })
      .then((response) => {
        setQueue({ animalId, rows: response.data })
        setQueueError(null)
      })
      .catch((error) => setQueueError(toFormError(error).message))
  }, [])

  useEffect(() => {
    loadAnimals()
  }, [loadAnimals])

  useEffect(() => {
    if (selectedId) loadQueue(selectedId)
  }, [selectedId, loadQueue])

  function choose(animalId) {
    setParams({ animal: String(animalId) })
    setShowHistory(false)
    setNotice(null)
  }

  function openDecision(row, action) {
    setPending({ row, action })
    setReason('')
    setReasonError(null)
    setDecisionError(null)
    setNotice(null)
  }

  async function confirmDecision() {
    const { row, action } = pending
    const trimmed = reason.trim()
    if (action === 'REJECT' && !trimmed) {
      setReasonError('Напишете причина за отказа.')
      return
    }
    setSending(true)
    setDecisionError(null)
    try {
      await DECISIONS[action].send(row.id, trimmed)
      setPending(null)
      setNotice(DECISIONS[action].done(row.applicantName ?? `кандидат №${row.applicantId}`))
    } catch (error) {
      // Someone else already changed it (or the 48 hours ran out): show the fresh queue
      if (error?.response?.data?.code === 'APPLICATION_INVALID_STATUS_TRANSITION') {
        setPending(null)
        setNotice('Заявлението вече е с друг статус. Опашката е обновена.')
      } else {
        setDecisionError(toFormError(error).message)
        return
      }
    } finally {
      setSending(false)
    }
    // Statuses, places and the counts on the left all change after a decision
    loadQueue(selectedId)
    loadAnimals()
  }

  const rows = queue?.animalId === selectedId ? queue.rows : null
  const active = rows?.filter((row) => row.position != null) ?? []
  const history = rows?.filter((row) => row.position == null) ?? []

  return (
    <section className="font-sans">
      <h1 className="font-display text-3xl font-bold sm:text-4xl">Заявления</h1>
      <p className="mt-1 text-ink/70">
        Опашката по животно: първият е най-отгоре. Одобрява се след разходка.
      </p>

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

      {animalsError && (
        <div className="mt-6">
          <FormError message={animalsError} />
        </div>
      )}

      {animals === null && !animalsError && <p className="mt-10 text-ink/70">Зареждане…</p>}

      {animals?.length === 0 && (
        <div className={`mt-6 rounded-3xl px-5 py-12 text-center ${GLASS}`}>
          <p className="font-bold">Няма заявления в ход.</p>
          <p className="mt-1 text-sm text-ink/60">
            Когато някой кандидатства, животното ще се появи тук.
          </p>
        </div>
      )}

      {animals?.length > 0 && (
        <div className="mt-6 grid items-start gap-6 lg:grid-cols-[260px_1fr]">
          {/* Animals with a queue: a list on wide screens, a row of chips on phones */}
          <nav
            aria-label="Животни"
            className={`flex gap-2 overflow-x-auto rounded-3xl p-2 lg:flex-col lg:overflow-visible ${GLASS}`}
          >
            {animals.map((animal) => {
              const current = animal.animalId === selectedId
              return (
                <button
                  key={animal.animalId}
                  type="button"
                  aria-current={current ? 'true' : undefined}
                  onClick={() => choose(animal.animalId)}
                  className={`flex shrink-0 cursor-pointer items-center justify-between gap-3 rounded-2xl px-4 py-2.5 text-left transition ${
                    current ? 'bg-deep text-white shadow-soft' : 'hover:bg-white/60'
                  }`}
                >
                  <span>
                    <span className="block font-bold">{animal.name}</span>
                    <span className={`block text-xs ${current ? 'text-white/70' : 'text-ink/60'}`}>
                      {SPECIES[animal.species] ?? animal.species}
                      {animal.status === 'RESERVED' && ' · резервирано'}
                    </span>
                  </span>
                  <span
                    aria-label={`${animal.activeApplications} заявления`}
                    className={`rounded-pill px-2 py-0.5 text-xs font-bold ${
                      current ? 'bg-white/20' : 'bg-deep/10'
                    }`}
                  >
                    {animal.activeApplications}
                  </span>
                </button>
              )
            })}
          </nav>

          <div className={`min-w-0 overflow-hidden rounded-3xl ${GLASS}`}>
            <div className="border-b border-white/70 px-5 py-4">
              <h2 className="font-display text-xl font-bold">{selected?.name ?? 'Опашка'}</h2>
              {rows && (
                <p className="text-sm text-ink/60">
                  {active.length === 1 ? '1 заявление в ход' : `${active.length} заявления в ход`}
                </p>
              )}
            </div>

            {queueError && (
              <div className="p-5">
                <FormError message={queueError} />
              </div>
            )}
            {!rows && !queueError && (
              <p className="px-5 py-10 text-center text-ink/70">Зареждане…</p>
            )}

            {rows && active.length === 0 && (
              <p className="px-5 py-10 text-center text-ink/70">Няма заявления в ход.</p>
            )}
            {active.length > 0 && (
              <ol>
                {active.map((row) => (
                  <ApplicationRow
                    key={row.id}
                    row={row}
                    onAction={openDecision}
                    onView={setViewingId}
                  />
                ))}
              </ol>
            )}

            {history.length > 0 && (
              <div className="border-t border-white/70">
                <button
                  type="button"
                  aria-expanded={showHistory}
                  onClick={() => setShowHistory((value) => !value)}
                  className="flex w-full cursor-pointer items-center justify-between px-5 py-3 text-sm font-bold text-ink/70 hover:bg-white/40"
                >
                  История ({history.length})
                  <span aria-hidden="true">{showHistory ? '▲' : '▼'}</span>
                </button>
                {showHistory && (
                  <ul className="bg-white/20">
                    {history.map((row) => (
                      <ApplicationRow
                        key={row.id}
                        row={row}
                        onAction={openDecision}
                        onView={setViewingId}
                      />
                    ))}
                  </ul>
                )}
              </div>
            )}
          </div>
        </div>
      )}

      <Modal
        open={pending !== null}
        onClose={() => !sending && setPending(null)}
        title={pending && DECISIONS[pending.action].title}
        className="max-w-[480px]"
      >
        {pending && (
          <>
            <p>
              <strong>{pending.row.applicantName ?? `Кандидат №${pending.row.applicantId}`}</strong>
              {' – '}
              {selected?.name}
            </p>
            <p className="mt-2 text-ink/70">{DECISIONS[pending.action].text}</p>

            {pending.action === 'REJECT' && (
              <div className="mt-5">
                <label htmlFor="reject-reason" className="mb-1 block px-1 text-sm font-bold">
                  Причина
                </label>
                <textarea
                  id="reject-reason"
                  rows={3}
                  maxLength={REASON_MAX}
                  value={reason}
                  onChange={(event) => {
                    setReason(event.target.value)
                    setReasonError(null)
                  }}
                  aria-invalid={reasonError ? true : undefined}
                  aria-describedby={reasonError ? 'reject-reason-error' : undefined}
                  className={`w-full rounded-2xl bg-mint/40 px-4 py-3 text-ink outline-none focus-visible:ring-2 focus-visible:ring-ink ${
                    reasonError ? 'ring-2 ring-danger' : ''
                  }`}
                />
                <p className="flex justify-between px-1 text-sm">
                  <span id="reject-reason-error" className="font-bold text-danger">
                    {reasonError}
                  </span>
                  <span className="text-ink/50">
                    {reason.length}/{REASON_MAX}
                  </span>
                </p>
              </div>
            )}

            {decisionError && (
              <div className="mt-4">
                <FormError message={decisionError} />
              </div>
            )}

            <div className="mt-6 flex flex-wrap items-center gap-4">
              <button
                type="button"
                disabled={sending}
                onClick={confirmDecision}
                className={`inline-flex h-11 cursor-pointer items-center rounded-pill px-7 font-bold text-white shadow-soft transition disabled:cursor-wait disabled:opacity-60 ${
                  pending.action === 'REJECT'
                    ? 'bg-danger hover:bg-danger/90'
                    : 'bg-linear-to-r from-leaf to-teal hover:opacity-90'
                }`}
              >
                {sending ? 'Изпращане…' : DECISIONS[pending.action].button}
              </button>
              <button
                type="button"
                disabled={sending}
                onClick={() => setPending(null)}
                className="cursor-pointer font-bold underline"
              >
                Назад
              </button>
            </div>
          </>
        )}
      </Modal>

      {viewingId !== null && (
        <ApplicationDetailsModal applicationId={viewingId} onClose={() => setViewingId(null)} />
      )}
    </section>
  )
}