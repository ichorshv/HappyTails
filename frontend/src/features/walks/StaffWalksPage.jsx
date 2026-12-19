import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import FormError from '../auth/FormError'
import { GLASS, SMALL_BUTTON } from '../admin/styles'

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

const ARROW =
    'flex size-10 cursor-pointer items-center justify-center rounded-pill bg-glass text-xl font-bold shadow-soft transition hover:bg-mint focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal'

/**
 * Walks screen of the admin panel (STAFF and ADMIN): the booked walks of one day,
 * by hour, with the animal and the applicant.
 */
export default function StaffWalksPage() {
    const [date, setDate] = useState(todayInSofia)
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

    return (
        <section className="font-sans">
            <h1 className="font-display text-3xl font-bold sm:text-4xl">Разходки</h1>
            <p className="mt-1 text-ink/70">
                Записаните от кандидатите разходки за избран ден. След разходката одобрявате или отказвате
                кандидата от „Заявления“.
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
                        className="rounded-pill bg-glass px-4 py-2 shadow-soft"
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
                    className="rounded-pill bg-glass px-5 py-2 font-bold shadow-soft"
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

            {walks && walks.length === 0 && (
                <div className={`mt-6 rounded-3xl px-5 py-12 text-center ${GLASS}`}>
                    <p className="font-bold">Няма записани разходки за този ден.</p>
                    <p className="mt-1 text-sm text-ink/60">
                        Когато кандидат запише час, разходката ще се появи тук.
                    </p>
                </div>
            )}

            {walks && walks.length > 0 && (
                <div className="mt-6">
                    <h2 className="mb-2 px-1 font-display text-xl font-bold capitalize">
                        {relative ? `${relative}, ` : ''}
                        {dayLabel}
                    </h2>
                    <ul className={`overflow-hidden rounded-3xl ${GLASS}`}>
                        {walks.map((walk) => {
                            const start = new Date(walk.startsAt)
                            const end = walk.endsAt ? new Date(walk.endsAt) : null
                            const applicantName =
                                walk.applicant?.fullName ?? `Кандидат №${walk.applicant?.id}`
                            const past = (end ?? start).getTime() < loadedAt
                            return (
                                <li
                                    key={walk.id}
                                    className={`flex flex-wrap items-center gap-x-6 gap-y-2 border-t border-white/70 px-5 py-4 first:border-t-0 ${
                                        past ? 'opacity-60' : ''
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
                                    {past && <span className="text-sm font-bold text-ink/60">Минала</span>}
                                    <Link to={`/admin/applications?animal=${walk.animal?.id}`} className={SMALL_BUTTON}>
                                        {past ? 'Към заявлението' : 'Решение по заявлението'}
                                    </Link>
                                </li>
                            )
                        })}
                    </ul>
                </div>
            )}
        </section>
    )
}
