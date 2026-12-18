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
const KEY = new Intl.DateTimeFormat('en-CA', { timeZone: TIME_ZONE })
const DAY_MS = 24 * 60 * 60 * 1000

/** "Днес" or "Утре" for those days, nothing for the others. */
function relativeDay(startsAt, now) {
    const key = KEY.format(new Date(startsAt))
    if (key === KEY.format(new Date(now))) return 'Днес'
    if (key === KEY.format(new Date(now + DAY_MS))) return 'Утре'
    return null
}

/** Groups the walks (already sorted by time) by calendar day. */
function groupByDay(walks) {
    const groups = []
    walks.forEach((walk) => {
        const label = DAY.format(new Date(walk.startsAt))
        const last = groups[groups.length - 1]
        if (last && last.label === label) {
            last.walks.push(walk)
        } else {
            groups.push({ label, walks: [walk] })
        }
    })
    return groups
}

/**
 * Walks screen of the admin panel (STAFF and ADMIN): all booked walks,
 * by day, with the animal and the applicant.
 */
export default function StaffWalksPage() {
    const [walks, setWalks] = useState(null)
    const [error, setError] = useState(null)
    const [loadedAt, setLoadedAt] = useState(0)
    const [showPast, setShowPast] = useState(false)

    useEffect(() => {
        let cancelled = false
        apiClient
            .get('/staff/walks')
            .then((response) => {
                if (!cancelled) {
                    setWalks(Array.isArray(response.data) ? response.data : [])
                    setLoadedAt(Date.now())
                    setError(null)
                }
            })
            .catch((err) => {
                if (!cancelled) setError(toFormError(err).message)
            })
        return () => {
            cancelled = true
        }
    }, [])

    const isPast = (walk) => (walk.endsAt ? new Date(walk.endsAt) : new Date(walk.startsAt)).getTime() < loadedAt
    const upcoming = (walks ?? []).filter((walk) => !isPast(walk))
    const past = (walks ?? []).filter(isPast).reverse()
    const describe = (list) =>
        groupByDay(list).map((group) => ({
            ...group,
            relative: relativeDay(group.walks[0].startsAt, loadedAt),
        }))

    function renderGroups(groups, dimmed) {
        return groups.map((group) => (
            <div key={group.label} className="mt-6">
                <h2 className="mb-2 px-1 font-display text-xl font-bold capitalize">
                    {group.relative ? `${group.relative}, ` : ''}
                    {group.label}
                </h2>
                <ul className={`overflow-hidden rounded-3xl ${GLASS} ${dimmed ? 'opacity-70' : ''}`}>
                    {group.walks.map((walk) => {
                        const start = new Date(walk.startsAt)
                        const end = walk.endsAt ? new Date(walk.endsAt) : null
                        const applicantName = walk.applicant?.name ?? `Кандидат №${walk.applicant?.id}`
                        return (
                            <li
                                key={walk.id}
                                className="flex flex-wrap items-center gap-x-6 gap-y-2 border-t border-white/70 px-5 py-4 first:border-t-0"
                            >
                                <span className="w-32 shrink-0 font-bold text-deep">
                                    {TIME.format(start)}
                                    {end ? ` – ${TIME.format(end)}` : ''}
                                </span>
                                <span className="min-w-0 flex-1 basis-40">
                                    <span className="block font-bold">{walk.animal?.name ?? 'Куче'}</span>
                                    <span className="block text-sm text-ink/60">
                                        {[applicantName, walk.applicant?.email].filter(Boolean).join(' · ')}
                                    </span>
                                </span>
                                <Link to={`/admin/applications?animal=${walk.animal?.id}`} className={SMALL_BUTTON}>
                                    {dimmed ? 'Към заявлението' : 'Решение по заявлението'}
                                </Link>
                            </li>
                        )
                    })}
                </ul>
            </div>
        ))
    }

    return (
        <section className="font-sans">
            <h1 className="font-display text-3xl font-bold sm:text-4xl">Разходки</h1>
            <p className="mt-1 text-ink/70">
                Записаните от кандидатите разходки. След разходката одобрявате или отказвате кандидата от
                „Заявления“.
            </p>

            {error && (
                <div className="mt-6">
                    <FormError message={error} />
                </div>
            )}

            {walks === null && !error && <p className="mt-10 text-ink/70">Зареждане…</p>}

            {walks && upcoming.length === 0 && (
                <div className={`mt-6 rounded-3xl px-5 py-12 text-center ${GLASS}`}>
                    <p className="font-bold">Няма предстоящи разходки.</p>
                    <p className="mt-1 text-sm text-ink/60">
                        Когато кандидат запише час, разходката ще се появи тук.
                    </p>
                </div>
            )}

            {renderGroups(describe(upcoming), false)}

            {past.length > 0 && (
                <div className="mt-8">
                    <button
                        type="button"
                        aria-expanded={showPast}
                        onClick={() => setShowPast((value) => !value)}
                        className={`${SMALL_BUTTON} gap-2`}
                    >
                        Минали разходки ({past.length})
                        <span aria-hidden="true">{showPast ? '▲' : '▼'}</span>
                    </button>
                    {showPast && renderGroups(describe(past), true)}
                </div>
            )}
        </section>
    )
}
