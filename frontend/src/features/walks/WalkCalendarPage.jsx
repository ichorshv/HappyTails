import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import Button from '../../shared/ui/Button'
import PageHeader from '../../shared/ui/PageHeader'
import StatePanel from '../../shared/ui/StatePanel'
import { CARD, EYEBROW } from '../../shared/ui/styles'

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
    const toast = useToast()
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
            toast.success('Разходката е записана', 'Изпратихме ти потвърждение.')
        } catch (err) {
            setError(toFormError(err, 'Не успяхме да запишем разходката. Опитай отново.').message)
            setSelectedSlot(null)
            setReloadKey((key) => key + 1)
        } finally {
            setBooking(false)
        }
    }

    if (missingParams) {
        return (
            <StatePanel
                error
                title="Липсват данни за животното или заявлението."
                text="Върни се към заявленията си и избери „Запази час“ от там."
                actions={[{ label: 'Моите заявления', to: '/applications/my' }]}
                className="my-8"
            />
        )
    }

    if (booked) {
        return (
            <StatePanel
                title="Разходката е записана!"
                text={`${longDayFormat.format(keyToDate(slotDayKey(booked.startsAt)))}, ${timeFormat.format(new Date(booked.startsAt))}`}
                actions={[
                    { label: 'Моите разходки', to: '/walks/my' },
                    { label: 'Начало', to: '/', secondary: true },
                ]}
                className="my-8"
            />
        )
    }

    const tile = (selected) =>
        selected ? 'border border-teal bg-teal text-white' : 'border border-deep/10 bg-white/80 text-deep hover:bg-mint'

    return (
        <section className="mx-auto flex w-full max-w-5xl flex-col gap-6 pb-20">
            <PageHeader eyebrow="Разходка" title="Запази час за разходка">
                Избери ден и час за опознавателна среща в приюта.
            </PageHeader>

            <div className="grid gap-6 lg:grid-cols-[1fr_20rem]">
                <div className={`${CARD} p-6 sm:p-8`}>
                    {error && (
                        <p role="alert" className="mb-4 rounded-[20px] bg-danger/10 px-5 py-3 font-sans text-sm font-bold text-danger">
                            {error}
                        </p>
                    )}

                    {loading && <p className="font-sans text-deep/80">Зареждане...</p>}
                    {!loading && !firstFreeDay && <p className="font-sans text-deep/80">В момента няма свободни часове.</p>}

                    {firstFreeDay && (
                        <>
                            <h2 className="mb-3 text-xl font-bold text-deep">Избери ден</h2>
                            <div className="grid grid-cols-7 gap-2 text-center">
                                {WEEKDAYS.map((name) => (
                                    <span key={name} className="font-sans text-sm font-bold text-deep/60">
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
                                            className={`flex cursor-pointer flex-col items-center rounded-2xl px-1 py-3 transition disabled:cursor-not-allowed disabled:opacity-40 ${tile(active)}`}
                                        >
                                            <span className="text-xl font-bold">{date.getUTCDate()}</span>
                                            <span className="font-sans text-xs">{monthFormat.format(date)}</span>
                                            <span className="font-sans text-xs font-bold">{free === 0 ? '—' : hoursLabel(free)}</span>
                                        </button>
                                    )
                                })}
                            </div>

                            <h2 className="mt-6 mb-3 text-xl font-bold text-deep">Избери час</h2>
                            <div className="flex flex-wrap gap-2">
                                {daySlots.map((slot) => (
                                    <button
                                        key={slot.startsAt}
                                        type="button"
                                        onClick={() => setSelectedSlot(slot.startsAt)}
                                        aria-pressed={slot.startsAt === selectedSlot}
                                        className={`h-11 cursor-pointer rounded-pill px-6 font-sans font-bold transition ${tile(slot.startsAt === selectedSlot)}`}
                                    >
                                        {timeFormat.format(new Date(slot.startsAt))}
                                    </button>
                                ))}
                            </div>
                        </>
                    )}
                </div>

                <aside className="flex flex-col gap-4 self-start">
                    <div className={`${CARD} p-5`}>
                        <p className={EYEBROW}>Кандидатстваш за</p>
                        <p className="mt-1 text-2xl font-bold text-deep">{animalName || 'животното'}</p>
                    </div>

                    <dl className={`${CARD} flex flex-col gap-2 p-5 font-sans text-deep`}>
                        <div className="flex justify-between gap-2">
                            <dt className="text-deep/60">Ден</dt>
                            <dd className="font-bold">{activeDay ? longDayFormat.format(keyToDate(activeDay)) : '—'}</dd>
                        </div>
                        <div className="flex justify-between gap-2">
                            <dt className="text-deep/60">Час</dt>
                            <dd className="font-bold">
                                {chosen
                                    ? `${timeFormat.format(new Date(chosen.startsAt))}${
                                          chosen.endsAt ? ` – ${timeFormat.format(new Date(chosen.endsAt))}` : ''
                                      }`
                                    : '—'}
                            </dd>
                        </div>
                        <div className="flex justify-between gap-2">
                            <dt className="text-deep/60">Място</dt>
                            <dd className="font-bold">В приюта</dd>
                        </div>
                    </dl>

                    <Button onClick={handleBook} disabled={!selectedSlot || booking} className="w-full">
                        {booking ? 'Записване...' : 'Запази разходката'}
                    </Button>
                </aside>
            </div>
        </section>
    )
}
