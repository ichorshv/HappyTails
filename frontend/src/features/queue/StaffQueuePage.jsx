import { useCallback, useEffect, useState } from 'react'
import { useOutletContext, useSearchParams } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import FormError from '../auth/FormError'
import { GLASS, SMALL_BUTTON, initials } from '../admin/styles'
import ApplicationDetailsModal from './ApplicationDetailsModal'
import { applicantLabel } from './decisionRules'
import DecisionDialog, { DecisionButtons } from './decisions'

const STATUS = {
  SUBMITTED: ['Подадено', 'bg-deep/10 text-deep'],
  WAITING: ['Чака ред', 'bg-deep/10 text-deep'],
  YOUR_TURN: ['Записва разходка', 'bg-deep/10 text-deep'],
  WALK_SCHEDULED: ['Разходка записана', 'bg-peach/25 text-deep'],
  APPROVED: ['Чака предаване', 'bg-peach/25 text-deep'],
  COMPLETED: ['Осиновено', 'bg-mint text-deep'],
  REJECTED: ['Отказано', 'bg-danger/10 text-danger'],
  WITHDRAWN: ['Оттеглено', 'bg-ink/5 text-ink/60'],
  EXPIRED: ['Изтекло', 'bg-ink/5 text-ink/60'],
}

const SPECIES = { DOG: 'Куче', CAT: 'Котка' }

const STEPS = ['Опашка', 'Записва разходка', 'Разходка и решение', 'Предаване', 'Осиновено']
const STEP_OF = { SUBMITTED: 0, WAITING: 0, YOUR_TURN: 1, WALK_SCHEDULED: 2, APPROVED: 3, COMPLETED: 4 }

const NEXT_STEP = {
  SUBMITTED: ['Адресът се проверява автоматично.', false],
  WAITING: ['Чака реда си. Няма какво да се прави.', false],
  YOUR_TURN: ['Кандидатът записва разходка. Няма какво да се прави.', false],
  WALK_SCHEDULED: ['След разходката: одобрете или откажете кандидата.', true],
  APPROVED: ['Когато животното бъде предадено, потвърдете предаването.', true],
}

const DATE = new Intl.DateTimeFormat('bg-BG', { day: 'numeric', month: 'short' })
const DATE_TIME = new Intl.DateTimeFormat('bg-BG', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
})

function StatusBadge({ status }) {
  const [label, colors] = STATUS[status] ?? [status, 'bg-ink/5']
  return (
    <span className={`rounded-pill px-2.5 py-0.5 text-xs font-bold whitespace-nowrap ${colors}`}>
      {label}
    </span>
  )
}

const HOUR = 3600000

function useNow() {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(id)
  }, [])
  return now
}

function timerTone(left) {
  if (left <= 0) return ['bg-ink/5 text-ink/60', 'bg-ink/30']
  if (left < 6 * HOUR) return ['bg-coral/15 text-danger', 'bg-coral motion-safe:animate-pulse']
  if (left < 24 * HOUR) return ['bg-peach/30 text-deep', 'bg-peach']
  return ['bg-leaf/15 text-deep', 'bg-leaf']
}

function formatLeft(ms) {
  const total = Math.floor(ms / 1000)
  const hours = Math.floor(total / 3600)
  const minutes = String(Math.floor((total % 3600) / 60)).padStart(2, '0')
  const seconds = String(total % 60).padStart(2, '0')
  return `${hours}:${minutes}:${seconds}`
}

function DeadlineTimer({ deadline }) {
  const now = useNow()
  const end = new Date(deadline).getTime()
  const left = end - now
  const [pill, dot] = timerTone(left)
  return (
    <span
      role="timer"
      title={`Срок да запише час за разходка: до ${DATE_TIME.format(end)}. След него заявлението изтича и редът минава към следващия.`}
      className={`inline-flex items-center gap-1.5 rounded-pill px-2.5 py-0.5 text-xs font-bold whitespace-nowrap tabular-nums ${pill}`}
    >
      <span aria-hidden="true" className={`size-2 rounded-full ${dot}`} />
      {left > 0 ? `Остават ${formatLeft(left)}` : 'Срокът изтече'}
    </span>
  )
}

function Progress({ status }) {
  const step = STEP_OF[status]
  if (step === undefined) return null
  return (
    <div className="mt-2 flex items-center gap-2" role="img" aria-label={`Стъпка ${step + 1} от ${STEPS.length}: ${STEPS[step]}`}>
      <span className="flex gap-1" aria-hidden="true">
        {STEPS.map((label, index) => (
          <span
            key={label}
            className={`h-1.5 w-6 rounded-full ${index <= step ? 'bg-teal' : 'bg-deep/10'}`}
          />
        ))}
      </span>
      <span className="text-xs font-bold text-deep/60" aria-hidden="true">
        {STEPS[step]}
      </span>
    </div>
  )
}

/** One application: place, applicant, what to do now and the buttons the status allows. */
function ApplicationRow({ row, walk, onAction, onView }) {
  const name = applicantLabel(row)
  const [nextText, yours] = (row.position != null && NEXT_STEP[row.status]) || [null, false]
  return (
    <li
      className={`flex flex-wrap items-center gap-x-4 gap-y-3 border-t border-white/70 px-5 py-4 first:border-t-0 ${
        yours ? 'bg-peach/15' : ''
      }`}
    >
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
          {row.turnDeadline && row.status === 'YOUR_TURN' && <DeadlineTimer deadline={row.turnDeadline} />}
          {yours && (
            <span className="rounded-pill bg-coral px-2.5 py-0.5 text-xs font-bold whitespace-nowrap text-white">
              Чака вас
            </span>
          )}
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
        {nextText && (
          <p className={`mt-1 text-sm ${yours ? 'font-bold text-deep' : 'text-ink/70'}`}>{nextText}</p>
        )}
        {walk && row.status === 'WALK_SCHEDULED' && (
          <p className="mt-0.5 text-sm text-ink/70">
            Разходка: {walk.relativeDay ?? walk.dayText}, {walk.timeText}
          </p>
        )}
        {row.position != null && <Progress status={row.status} />}
        {row.rejectionReason && (
          <p className="mt-0.5 text-sm text-danger">Причина: {row.rejectionReason}</p>
        )}
      </div>

      <div className="flex flex-wrap gap-2">
        <button type="button" onClick={() => onView(row.id)} className={SMALL_BUTTON}>
          Виж данните
        </button>
        <DecisionButtons row={row} onAction={onAction} />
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
  const summary = useOutletContext()
  const [params, setParams] = useSearchParams()
  const [animals, setAnimals] = useState(null)
  const [animalsError, setAnimalsError] = useState(null)
  const [queue, setQueue] = useState(null)
  const [queueError, setQueueError] = useState(null)
  const [showHistory, setShowHistory] = useState(false)
  const toast = useToast()
  // { row, action } while a decision waits for confirmation
  const [pending, setPending] = useState(null)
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
  }

  function openDecision(row, action) {
    setPending({ row, action })
  }

  function handleDone({ type = 'success', title, text }) {
    setPending(null)
    toast[type](title, text)
    loadQueue(selectedId)
    loadAnimals()
    summary?.reload?.()
  }

  const walkByApplication = new Map((summary?.walks ?? []).map((walk) => [walk.applicationId, walk]))
  const rows = queue?.animalId === selectedId ? queue.rows : null
  const active = rows?.filter((row) => row.position != null) ?? []
  const history = rows?.filter((row) => row.position == null) ?? []

  return (
    <section className="font-sans">
      <h1 className="font-display text-3xl font-bold sm:text-4xl">Заявления</h1>
      <p className="mt-1 text-ink/70">
        Опашката и записването на разходка стават автоматично. Вие действате само там, където пише
        „Чака вас“: след разходката (одобрявате или отказвате) и когато животното бъде предадено.
      </p>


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
        <div className="mt-6 grid items-start gap-6 lg:grid-cols-[16.25rem_1fr]">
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
                  <span className="flex items-center gap-2">
                    {summary?.byAnimal?.[animal.animalId] > 0 && (
                      <span
                        title="Чака решение"
                        className="size-2.5 rounded-full bg-coral ring-2 ring-white/70"
                      >
                        <span className="sr-only">Чака решение</span>
                      </span>
                    )}
                    <span
                      aria-label={`${animal.activeApplications} заявления`}
                      className={`rounded-pill px-2 py-0.5 text-xs font-bold ${
                        current ? 'bg-white/20' : 'bg-deep/10'
                      }`}
                    >
                      {animal.activeApplications}
                    </span>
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
                    walk={walkByApplication.get(row.id)}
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
                        walk={walkByApplication.get(row.id)}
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

      {pending && (
        <DecisionDialog
          key={`${pending.row.id}-${pending.action}`}
          pending={pending}
          animalName={selected?.name}
          onClose={() => setPending(null)}
          onDone={handleDone}
        />
      )}

      {viewingId !== null && (
        <ApplicationDetailsModal applicationId={viewingId} onClose={() => setViewingId(null)} />
      )}
    </section>
  )
}