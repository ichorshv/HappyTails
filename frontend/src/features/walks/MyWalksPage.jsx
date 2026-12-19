import { useEffect, useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import PageHeader from '../../shared/ui/PageHeader'
import StatePanel from '../../shared/ui/StatePanel'
import { CARD, DANGER, SECONDARY } from '../../shared/ui/styles'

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
    const toast = useToast()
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
            toast.success('Разходката е отказана', 'Часът отново е свободен за други кандидати.')
        } catch (err) {
            setError(toFormError(err, 'Не успяхме да откажем разходката. Опитай отново.').message)
        } finally {
            setCancellingId(null)
            setConfirmId(null)
            setReloadKey((key) => key + 1)
        }
    }

    return (
        <section className="mx-auto flex w-full max-w-5xl flex-col gap-6 pb-20">
            <PageHeader eyebrow="Моят профил" title="Моите разходки">
                Предстоящите ти срещи с животните в приюта. Ако не можеш да дойдеш, откажи разходката, за да я получи друг.
            </PageHeader>

            {error && (
                <p role="alert" className="rounded-[20px] bg-danger/10 px-5 py-4 font-sans text-sm font-bold text-danger">
                    {error}
                </p>
            )}

            {loading && (
                <div aria-busy="true" aria-label="Зареждане" className="flex flex-col gap-3">
                    {[0, 1].map((i) => (
                        <div key={i} className="h-28 animate-pulse rounded-[28px] bg-white/60" />
                    ))}
                </div>
            )}

            {!loading && walks.length === 0 && (
                <StatePanel
                    title="Нямаш предстоящи разходки."
                    text="Когато дойде твоят ред, ще можеш да запазиш час от „Моите заявления“."
                    actions={[{ label: 'Моите заявления', to: '/applications/my' }]}
                />
            )}

            <ul className="flex flex-col gap-3">
                {walks.map((walk) => {
                    const start = new Date(walk.startsAt)
                    const end = walk.endsAt ? new Date(walk.endsAt) : null
                    const asking = confirmId === walk.id
                    const busy = cancellingId === walk.id
                    return (
                        <li key={walk.id} className={`${CARD} flex flex-col gap-4 p-5 sm:flex-row sm:items-center sm:justify-between sm:p-6`}>
                            <div>
                                <h2 className="text-2xl font-bold text-deep">{walk.animal?.name ?? 'Животното'}</h2>
                                <p className="mt-1 font-sans text-base text-deep/80 first-letter:uppercase">{dayFormat.format(start)}</p>
                                <p className="font-sans text-base font-bold text-deep">
                                    {timeFormat.format(start)}
                                    {end ? ` – ${timeFormat.format(end)}` : ''}
                                </p>
                            </div>

                            {!asking && (
                                <button type="button" onClick={() => setConfirmId(walk.id)} className={SECONDARY}>
                                    Откажи
                                </button>
                            )}

                            {asking && (
                                <div className="flex flex-col gap-3 sm:items-end">
                                    <p className="font-sans text-base font-bold text-deep">Сигурен ли си, че искаш да откажеш?</p>
                                    <div className="flex gap-2">
                                        <button type="button" disabled={busy} onClick={() => handleCancel(walk.id)} className={DANGER}>
                                            {busy ? 'Отказване...' : 'Да, откажи'}
                                        </button>
                                        <button type="button" disabled={busy} onClick={() => setConfirmId(null)} className={SECONDARY}>
                                            Не
                                        </button>
                                    </div>
                                </div>
                            )}
                        </li>
                    )
                })}
            </ul>
        </section>
    )
}
