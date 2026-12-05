import { useEffect, useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import FormError from '../auth/FormError'
import { GLASS } from '../admin/styles'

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

    useEffect(() => {
        let cancelled = false
        apiClient
            .get('/staff/walks')
            .then((response) => {
                if (!cancelled) {
                    setWalks(Array.isArray(response.data) ? response.data : [])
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

    const groups = walks ? groupByDay(walks) : []

    return (
        <section className="font-sans">
            <h1 className="font-display text-3xl font-bold sm:text-4xl">Разходки</h1>
            <p className="mt-1 text-ink/70">Предстоящи резервирани разходки по дни.</p>

            {error && (
                <div className="mt-6">
                    <FormError message={error} />
                </div>
            )}

            {walks === null && !error && <p className="mt-10 text-ink/70">Зареждане…</p>}

            {walks && walks.length === 0 && (
                <div className={`mt-6 rounded-3xl px-5 py-12 text-center ${GLASS}`}>
                    <p className="font-bold">Няма резервирани разходки.</p>
                    <p className="mt-1 text-sm text-ink/60">
                        Когато кандидат резервира час, разходката ще се появи тук.
                    </p>
                </div>
            )}

            {groups.map((group) => (
                <div key={group.label} className="mt-6">
                    <h2 className="mb-2 px-1 font-display text-xl font-bold capitalize">{group.label}</h2>
                    <ul className={`overflow-hidden rounded-3xl ${GLASS}`}>
                        {group.walks.map((walk) => {
                            const start = new Date(walk.startsAt)
                            const end = walk.endsAt ? new Date(walk.endsAt) : null
                            const applicantName = walk.applicant?.name ?? `Кандидат №${walk.applicant?.id}`
                            return (
                                <li
                                    key={walk.id}
                                    className="flex flex-wrap items-center gap-x-6 gap-y-1 border-t border-white/70 px-5 py-4 first:border-t-0"
                                >
                  <span className="w-32 shrink-0 font-bold text-deep">
                    {TIME.format(start)}
                      {end ? ` - ${TIME.format(end)}` : ''}
                  </span>
                                    <span className="min-w-0 flex-1 basis-40">
                    <span className="block font-bold">{walk.animal?.name ?? 'Куче'}</span>
                    <span className="block text-sm text-ink/60">
                      {[applicantName, walk.applicant?.email].filter(Boolean).join(' · ')}
                    </span>
                  </span>
                                </li>
                            )
                        })}
                    </ul>
                </div>
            ))}
        </section>
    )
}