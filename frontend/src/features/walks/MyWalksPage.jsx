import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import apiClient, { toFormError } from '../../shared/apiClient'
import Button from '../../shared/ui/Button'

const TIME_ZONE = 'Europe/Sofia'

const dayFormat = new Intl.DateTimeFormat('bg-BG', {
    timeZone: TIME_ZONE,
    weekday: 'long',
    day: 'numeric',
    month: 'long',
})
const timeFormat = new Intl.DateTimeFormat('bg-BG', {
    timeZone: TIME_ZONE,
    hour: '2-digit',
    minute: '2-digit',
})

/** Applicant's upcoming walks with a cancel button: /walks/my */
export default function MyWalksPage() {
    const [walks, setWalks] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [reloadKey, setReloadKey] = useState(0)
    const [confirmId, setConfirmId] = useState(null)
    const [cancellingId, setCancellingId] = useState(null)

    useEffect(() => {
        let cancelled = false
        apiClient
            .get('/walks/my')
            .then((response) => {
                if (!cancelled) {
                    setWalks(Array.isArray(response.data) ? response.data : [])
                }
            })
            .catch((err) => {
                if (!cancelled) {
                    setError(toFormError(err, 'Не успяхме да заредим разходките ти.').message)
                }
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => {
            cancelled = true
        }
    }, [reloadKey])

    async function handleCancel(id) {
        setCancellingId(id)
        setError('')
        try {
            await apiClient.delete(`/walks/${id}`)
        } catch (err) {
            setError(toFormError(err, 'Не успяхме да откажем разходката. Опитайте отново.').message)
        } finally {
            setCancellingId(null)
            setConfirmId(null)
            setReloadKey((key) => key + 1)
        }
    }

    return (
        <main className="mx-auto flex w-full max-w-3xl flex-col gap-6 p-4 text-ink">
            <h1 className="text-center text-3xl font-bold">Моите разходки</h1>

            {error && (
                <p role="alert" className="rounded-pill bg-danger px-6 py-2 text-center text-white">
                    {error}
                </p>
            )}

            {loading && <p className="text-center">Зареждане...</p>}

            {!loading && walks.length === 0 && (
                <section className="rounded-3xl bg-glass p-6 text-center shadow-soft">
                    <p>Нямаш предстоящи разходки.</p>
                    <Link to="/" className="font-bold underline">
                        Начало
                    </Link>
                </section>
            )}

            {walks.map((walk) => {
                const start = new Date(walk.startsAt)
                const end = walk.endsAt ? new Date(walk.endsAt) : null
                const asking = confirmId === walk.id
                const busy = cancellingId === walk.id
                return (
                    <section
                        key={walk.id}
                        className="flex flex-col gap-3 rounded-3xl bg-glass p-6 shadow-soft sm:flex-row sm:items-center sm:justify-between"
                    >
                        <div>
                            <p className="text-2xl font-bold">{walk.animal?.name ?? 'Кучето'}</p>
                            <p className="text-xl">{dayFormat.format(start)}</p>
                            <p className="text-lg">
                                {timeFormat.format(start)}
                                {end ? ` - ${timeFormat.format(end)}` : ''}
                            </p>
                        </div>

                        {!asking && (
                            <Button onClick={() => setConfirmId(walk.id)}>Откажи</Button>
                        )}

                        {asking && (
                            <div className="flex flex-col gap-2">
                                <p className="font-bold">Сигурна ли си, че искаш да откажеш?</p>
                                <div className="flex gap-2">
                                    <button
                                        type="button"
                                        disabled={busy}
                                        onClick={() => handleCancel(walk.id)}
                                        className="rounded-pill bg-danger px-5 py-2 font-bold text-white"
                                    >
                                        {busy ? 'Отказване...' : 'Да, откажи'}
                                    </button>
                                    <button
                                        type="button"
                                        disabled={busy}
                                        onClick={() => setConfirmId(null)}
                                        className="rounded-pill bg-glass px-5 py-2 font-bold shadow-soft"
                                    >
                                        Не
                                    </button>
                                </div>
                            </div>
                        )}
                    </section>
                )
            })}
        </main>
    )
}