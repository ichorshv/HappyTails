import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import Button from '../../shared/ui/Button'

const TIME_ZONE = 'Europe/Sofia'
const WEEKDAYS = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Нд']
const DAYS_SHOWN = 21
const DAY_MS = 24 * 60 * 60 * 1000

const keyFormat = new Intl.DateTimeFormat('en-CA', { timeZone: TIME_ZONE })
const timeFormat = new Intl.DateTimeFormat('bg-BG', {
    timeZone: TIME_ZONE,
    hour: '2-digit',
    minute: '2-digit',
})
const longDayFormat = new Intl.DateTimeFormat('bg-BG', {
    timeZone: 'UTC',
    weekday: 'long',
    day: 'numeric',
    month: 'long',
})
const monthFormat = new Intl.DateTimeFormat('bg-BG', { timeZone: 'UTC', month: 'short' })

function slotDayKey(iso) {
    return keyFormat.format(new Date(iso))
}

function keyToDate(key) {
    return new Date(`${key}T12:00:00Z`)
}

function buildDays() {
    const today = keyToDate(keyFormat.format(new Date()))
    const mondayShift = (today.getUTCDay() + 6) % 7
    const start = today.getTime() - mondayShift * DAY_MS
    return Array.from({ length: DAYS_SHOWN }, (_, i) =>
        new Date(start + i * DAY_MS).toISOString().slice(0, 10),
    )
}

function hoursLabel(count) {
    return `${count} ${count === 1 ? 'час' : 'часа'}`
}

/** Calendar where an applicant books a walk: /walks/book?animalId=5&applicationId=12 */
export default function WalkCalendarPage() {
    const [params] = useSearchParams()
    const animalId = params.get('animalId')
    const applicationId = params.get('applicationId')
    const missingParams = !animalId || !applicationId

    const [slots, setSlots] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [reloadKey, setReloadKey] = useState(0)
    const [selectedDay, setSelectedDay] = useState(null)
    const [selectedSlot, setSelectedSlot] = useState(null)
    const [booking, setBooking] = useState(false)
    const [booked, setBooked] = useState(null)
    const [animalName, setAnimalName] = useState('')

    useEffect(() => {
        if (!animalId) {
            return undefined
        }
        let cancelled = false
        apiClient
            .get('/walks/slots', { params: { animalId } })
            .then((response) => {
                if (cancelled) return
                const data = Array.isArray(response.data) ? response.data : (response.data.slots ?? [])
                setSlots(
                    data.map((slot) =>
                        typeof slot === 'string' ? { startsAt: slot, endsAt: null } : slot,
                    ),
                )
            })
            .catch((err) => {
                if (!cancelled) {
                    setError(toFormError(err, 'Не успяхме да заредим свободните часове.').message)
                }
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => {
            cancelled = true
        }
    }, [animalId, reloadKey])

    // The name is only decoration, so a failure here is ignored.
    useEffect(() => {
        if (!animalId) {
            return undefined
        }
        let cancelled = false
        apiClient
            .get(`/animals/${animalId}`)
            .then((response) => {
                if (!cancelled) setAnimalName(response.data?.name ?? '')
            })
            .catch(() => {})
        return () => {
            cancelled = true
        }
    }, [animalId])

    const slotsByDay = useMemo(() => {
        const groups = new Map()
        for (const slot of slots) {
            const key = slotDayKey(slot.startsAt)
            if (!groups.has(key)) groups.set(key, [])
            groups.get(key).push(slot)
        }
        return groups
    }, [slots])

    const days = useMemo(() => buildDays(), [])
    const firstFreeDay = days.find((key) => slotsByDay.has(key))
    const activeDay = selectedDay && slotsByDay.has(selectedDay) ? selectedDay : firstFreeDay
    const daySlots = activeDay ? slotsByDay.get(activeDay) : []
    const chosen = daySlots.find((slot) => slot.startsAt === selectedSlot)

    async function handleBook() {
        setBooking(true)
        setError('')
        try {
            const response = await apiClient.post('/walks', {
                applicationId: Number(applicationId),
                startsAt: selectedSlot,
            })
            setBooked(response.data)
        } catch (err) {
            setError(toFormError(err, 'Не успяхме да запишем разходката. Опитайте отново.').message)
            setSelectedSlot(null)
            setReloadKey((key) => key + 1)
        } finally {
            setBooking(false)
        }
    }

    if (missingParams) {
        return (
            <main className="flex min-h-[60vh] flex-col items-center justify-center gap-4 p-4 text-ink">
                <p>Липсват данни за кучето или заявката. Върнете се и опитайте отново.</p>
                <Link to="/" className="font-bold underline">
                    Начало
                </Link>
            </main>
        )
    }

    if (booked) {
        return (
            <main className="flex min-h-[60vh] flex-col items-center justify-center gap-4 p-4 text-ink">
                <h1 className="text-3xl font-bold">Разходката е записана!</h1>
                <p className="text-xl">
                    {longDayFormat.format(keyToDate(slotDayKey(booked.startsAt)))},{' '}
                    {timeFormat.format(new Date(booked.startsAt))}
                </p>
                <Link to="/" className="font-bold underline">
                    Начало
                </Link>
            </main>
        )
    }

    return (
        <main className="mx-auto grid w-full max-w-6xl gap-6 p-4 text-ink lg:grid-cols-[1fr_20rem]">
            <section className="rounded-3xl bg-glass p-6 shadow-soft">
                <h1 className="mb-6 text-center text-3xl font-bold">Запази час за разходка</h1>

                {error && (
                    <p role="alert" className="mb-4 rounded-pill bg-danger px-6 py-2 text-white">
                        {error}
                    </p>
                )}

                {loading && <p>Зареждане...</p>}
                {!loading && !firstFreeDay && <p>В момента няма свободни часове.</p>}

                {firstFreeDay && (
                    <>
                        <h2 className="mb-3 text-xl font-bold">Избери ден</h2>
                        <div className="grid grid-cols-7 gap-2 text-center">
                            {WEEKDAYS.map((name) => (
                                <span key={name} className="text-sm font-bold opacity-60">
                                    {name}
                                </span>
                            ))}
                            {days.map((key) => {
                                const free = slotsByDay.get(key)?.length ?? 0
                                const date = keyToDate(key)
                                const active = key === activeDay
                                return (
                                    <button
                                        key={key}
                                        type="button"
                                        disabled={free === 0}
                                        onClick={() => {
                                            setSelectedDay(key)
                                            setSelectedSlot(null)
                                        }}
                                        aria-pressed={active}
                                        className={`flex flex-col items-center rounded-2xl px-1 py-3 transition ${
                                            active
                                                ? 'bg-leaf font-bold text-white'
                                                : 'bg-glass shadow-soft hover:bg-mint/70'
                                        } ${free === 0 ? 'opacity-40' : ''}`}
                                    >
                                        <span className="text-xl font-bold">{date.getUTCDate()}</span>
                                        <span className="text-xs">{monthFormat.format(date)}</span>
                                        <span className="text-xs font-bold">
                                            {free === 0 ? '—' : hoursLabel(free)}
                                        </span>
                                    </button>
                                )
                            })}
                        </div>

                        <h2 className="mb-3 mt-6 text-xl font-bold">Избери час</h2>
                        <div className="flex flex-wrap gap-2">
                            {daySlots.map((slot) => (
                                <button
                                    key={slot.startsAt}
                                    type="button"
                                    onClick={() => setSelectedSlot(slot.startsAt)}
                                    aria-pressed={slot.startsAt === selectedSlot}
                                    className={`rounded-pill px-5 py-2 font-bold shadow-soft transition ${
                                        slot.startsAt === selectedSlot
                                            ? 'bg-leaf text-white'
                                            : 'bg-glass hover:bg-mint/70'
                                    }`}
                                >
                                    {timeFormat.format(new Date(slot.startsAt))}
                                </button>
                            ))}
                        </div>
                    </>
                )}
            </section>

            <aside className="flex flex-col gap-4 self-start">
                <div className="rounded-3xl bg-glass p-4 shadow-soft">
                    <p className="text-xs font-bold uppercase tracking-wide text-danger">
                        Кандидатствате за
                    </p>
                    <p className="text-2xl font-bold">{animalName || 'кучето'}</p>
                </div>

                <dl className="flex flex-col gap-2 rounded-3xl bg-glass p-4 shadow-soft">
                    <div className="flex justify-between gap-2">
                        <dt className="opacity-60">Ден</dt>
                        <dd className="font-bold">
                            {activeDay ? longDayFormat.format(keyToDate(activeDay)) : '—'}
                        </dd>
                    </div>
                    <div className="flex justify-between gap-2">
                        <dt className="opacity-60">Час</dt>
                        <dd className="font-bold">
                            {chosen
                                ? `${timeFormat.format(new Date(chosen.startsAt))}${
                                    chosen.endsAt
                                        ? ` – ${timeFormat.format(new Date(chosen.endsAt))}`
                                        : ''
                                }`
                                : '—'}
                        </dd>
                    </div>
                    <div className="flex justify-between gap-2">
                        <dt className="opacity-60">Място</dt>
                        <dd className="font-bold">В приюта</dd>
                    </div>
                </dl>

                <Button onClick={handleBook} disabled={!selectedSlot || booking}>
                    {booking ? 'Записване...' : 'Запази разходката'}
                </Button>
            </aside>
        </main>
    )
}