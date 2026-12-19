import { useEffect, useState } from 'react'
import { useOutletContext, useSearchParams } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import FormError from '../auth/FormError'
import { GLASS, SMALL_BUTTON } from '../admin/styles'
import ApplicationDetailsModal from '../queue/ApplicationDetailsModal'
import DecisionDialog, { DecisionButtons } from '../queue/decisions'

const TIME_ZONE = 'Europe/Sofia'

const DAY = new Intl.DateTimeFormat('bg-BG', {
    timeZone: TIME_ZONE,
    weekday: 'long',
    day: 'numeric',
    month: 'long',
})
const TIME = new Intl.DateTimeFormat('bg-BG', {
    timeZone: TIME_ZONE,
    hour: '2-digit',
    minute: '2-digit',
})
// The Swedish locale prints a date as YYYY-MM-DD, the format of the date input and of the API.
const ISO_DAY = new Intl.DateTimeFormat('sv-SE', { timeZone: TIME_ZONE })

function todayInSofia() {
    return ISO_DAY.format(new Date())
}

function shiftDay(date, days) {
    const moved = new Date(`${date}T12:00:00Z`)
    moved.setUTCDate(moved.getUTCDate() + days)
    return moved.toISOString().slice(0, 10)
}

function relativeDay(date) {
    const today = todayInSofia()
    if (date === today) return 'Днес'
    if (date === shiftDay(today, 1)) return 'Утре'
    return null
}

const CONTROL =
    'border border-deep/10 bg-white/70 text-deep shadow-soft transition hover:bg-white focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal'

const ARROW = `flex size-10 cursor-pointer items-center justify-center rounded-pill text-xl font-bold ${CONTROL}`

/**
 * Walks screen of the admin panel (STAFF and ADMIN): the booked walks of one day,
 * by hour, with the animal and the applicant.
 */
export default function StaffWalksPage() {
    const summary = useOutletContext()
    const [params] = useSearchParams()
    const toast = useToast()
    const [date, setDate] = useState(() => {
        const fromAddress = params.get('date')
        return /^\d{4}-\d{2}-\d{2}$/.test(fromAddress ?? '') ? fromAddress : todayInSofia()
    })
    const [pending, setPending] = useState(null)
    const [viewingId, setViewingId] = useState(null)
    const [result, setResult] = useState({ date: null, walks: null, error: null })
    const [loadedAt, setLoadedAt] = useState(0)

    useEffect(() => {
        if (!date) return undefined
        let cancelled = false
        apiClient
            .get('/admin/walks', { params: { date } })
            .then((response) => {
                if (!cancelled) {
                    const walks = Array.isArray(response.data) ? response.data : []
                    setResult({ date, walks, error: null })
                    setLoadedAt(Date.now())
                }
            })
            .catch((err) => {
                if (!cancelled) setResult({ date, walks: null, error: toFormError(err).message })
            })
        return () => {
            cancelled = true
        }
    }, [date])

    const loaded = result.date === date
    const walks = loaded ? result.walks : null
    const error = loaded ? result.error : null
    const loading = Boolean(date) && !loaded
    const dayLabel = date ? DAY.format(new Date(`${date}T12:00:00Z`)) : ''
    const relative = date ? relativeDay(date) : null
    const isToday = date === todayInSofia()
    const tasks = new Map(
        [...(summary?.toApprove ?? []), ...(summary?.toComplete ?? [])].map((task) => [task.id, task]),
    )

    function handleDone({ type = 'success', title, text }) {
        setPending(null)
        toast[type](title, text)
        summary?.reload?.()
    }

    return (
        <section className="font-sans">
            <h1 className="font-display text-3xl font-bold sm:text-4xl">Разходки</h1>
            <p className="mt-1 text-ink/70">
                Записаните от кандидатите разходки за избран ден. След разходката одобрявате или отказвате
                кандидата от същия ред.
            </p>

            <div className="mt-6 flex flex-wrap items-center gap-3">
                <button
                    type="button"
                    aria-label="Предишен ден"
                    disabled={!date}
                    onClick={() => setDate(shiftDay(date, -1))}
                    className={ARROW}
                >
                    ‹
                </button>
                <label className="flex items-center gap-2 font-bold" htmlFor="walks-date">
                    Ден
                    <input
                        id="walks-date"
                        type="date"
                        value={date}
                        onChange={(event) => setDate(event.target.value)}
                        className={`cursor-pointer rounded-pill px-4 py-2 ${CONTROL}`}
                    />
                </label>
                <button
                    type="button"
                    aria-label="Следващ ден"
                    disabled={!date}
                    onClick={() => setDate(shiftDay(date, 1))}
                    className={ARROW}
                >
                    ›
                </button>
                <button
                    type="button"
                    onClick={() => setDate(todayInSofia())}
                    aria-pressed={isToday}
                    className={`h-10 cursor-pointer rounded-pill border px-5 font-bold shadow-soft transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal ${
                        isToday
                            ? 'border-transparent bg-deep text-white'
                            : 'border-deep/20 bg-white/70 text-deep hover:border-transparent hover:bg-deep hover:text-white'
                    }`}
                >
                    Днес
                </button>
            </div>

            {!date && <p className="mt-6 text-ink/70">Избери ден, за да видиш разходките.</p>}

            {error && (
                <div className="mt-6">
                    <FormError message={error} />
                </div>
            )}

            {loading && <p className="mt-10 text-ink/70">Зареждане…</p>}

            {walks && (
                <div className="mt-6">
                    <h2 className="mb-2 px-1 font-display text-xl font-bold first-letter:uppercase">
                        {relative ? `${relative}, ` : ''}
                        {dayLabel}
                    </h2>
                    {walks.length === 0 && (
                        <div className={`rounded-3xl px-5 py-14 text-center ${GLASS}`}>
                            <p className="font-bold">Няма записани разходки за този ден.</p>
                            <p className="mt-1 text-sm text-ink/60">
                                Когато кандидат запише час, разходката ще се появи тук.
                            </p>
                        </div>
                    )}
                    {walks.length > 0 && (
                        <ul className={`overflow-hidden rounded-3xl ${GLASS}`}>
                            {walks.map((walk) => {
                                const start = new Date(walk.startsAt)
                                const end = walk.endsAt ? new Date(walk.endsAt) : null
                                const applicantName =
                                    walk.applicant?.fullName ?? `Кандидат №${walk.applicant?.id}`
                                const past = (end ?? start).getTime() < loadedAt
                                const task = tasks.get(walk.applicationId)
                                return (
                                    <li
                                        key={walk.id}
                                        className={`flex flex-wrap items-center gap-x-6 gap-y-2 border-t border-white/70 px-5 py-4 first:border-t-0 ${
                                            past && !task ? 'opacity-60' : ''
                                        }`}
                                    >
                                        <span className="w-32 shrink-0 font-bold text-deep">
                                            {TIME.format(start)}
                                            {end ? ` – ${TIME.format(end)}` : ''}
                                        </span>
                                        <span className="min-w-0 flex-1 basis-40">
                                            <span className="block font-bold">{walk.animal?.name ?? 'Куче'}</span>
                                            <span className="block text-sm text-ink/60">{applicantName}</span>
                                        </span>
                                        {past && !task && <span className="text-sm font-bold text-ink/60">Минала</span>}
                                        {past && task?.status === 'WALK_SCHEDULED' && (
                                            <span className="rounded-pill bg-coral px-2.5 py-0.5 text-xs font-bold whitespace-nowrap text-white">
                                                Чака решение
                                            </span>
                                        )}
                                        {task?.status === 'APPROVED' && (
                                            <span className="rounded-pill bg-peach/25 px-2.5 py-0.5 text-xs font-bold whitespace-nowrap text-deep">
                                                Одобрен
                                            </span>
                                        )}
                                        <div className="flex flex-wrap gap-2">
                                            <button
                                                type="button"
                                                onClick={() => setViewingId(walk.applicationId)}
                                                className={SMALL_BUTTON}
                                            >
                                                Виж данните
                                            </button>
                                            {past && task && (
                                                <DecisionButtons
                                                    row={task}
                                                    onAction={(row, action) => setPending({ row, action })}
                                                />
                                            )}
                                        </div>
                                    </li>
                                )
                            })}
                        </ul>
                    )}
                </div>
            )}

            {pending && (
                <DecisionDialog
                    key={`${pending.row.id}-${pending.action}`}
                    pending={pending}
                    animalName={pending.row.animalName}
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
