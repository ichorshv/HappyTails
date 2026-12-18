import { useEffect, useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import Input from '../../shared/ui/Input'
import FormError from '../auth/FormError'
import { CTA, GLASS } from './styles'

const TIME_PATTERN = /^([01]\d|2[0-3]):[0-5]\d$/

/** "60" -> 60; anything that is not a whole number -> NaN. */
function toWholeNumber(text) {
    const clean = String(text).trim()
    return /^\d+$/.test(clean) ? Number(clean) : Number.NaN
}

/** The same limits as the server (WalkSettingsDto), so most mistakes are caught before sending. */
function validate(values) {
    const errors = {}

    const start = values.workStart.trim()
    const end = values.workEnd.trim()
    if (!TIME_PATTERN.test(start)) errors.workStart = 'Въведете час във формат ЧЧ:ММ, например 09:00.'
    if (!TIME_PATTERN.test(end)) errors.workEnd = 'Въведете час във формат ЧЧ:ММ, например 17:00.'
    else if (!errors.workStart && start >= end) errors.workEnd = 'Краят трябва да е след началото.'

    const slot = toWholeNumber(values.slotMinutes)
    if (Number.isNaN(slot) || slot < 1) errors.slotMinutes = 'Въведете цяло число над 0.'

    const staff = toWholeNumber(values.staffCount)
    if (Number.isNaN(staff) || staff < 1) errors.staffCount = 'Въведете цяло число над 0.'

    return errors
}

/** Server answer -> the texts shown in the inputs. */
function toValues(settings) {
    return {
        workStart: settings.workStart,
        workEnd: settings.workEnd,
        slotMinutes: String(settings.slotMinutes),
        staffCount: String(settings.staffCount),
    }
}

/**
 * Settings of the walks (GET and PUT /api/admin/walk-settings, admin only):
 * working hours, length of one walk and how many walks can run at the same time.
 */
export default function WalkSettingsForm() {
    const [values, setValues] = useState(null)
    const [loadError, setLoadError] = useState(null)
    const [errors, setErrors] = useState({})
    const [formError, setFormError] = useState(null)
    const [notice, setNotice] = useState(null)
    const [submitting, setSubmitting] = useState(false)

    useEffect(() => {
        let current = true
        apiClient
            .get('/admin/walk-settings')
            .then((response) => current && setValues(toValues(response.data)))
            .catch((error) => current && setLoadError(toFormError(error).message))
        return () => {
            current = false
        }
    }, [])

    function change(field, value) {
        setValues((previous) => ({ ...previous, [field]: value }))
        setNotice(null)
    }

    async function handleSubmit(event) {
        event.preventDefault()
        const found = validate(values)
        setErrors(found)
        setFormError(null)
        setNotice(null)
        if (Object.keys(found).length > 0) return

        setSubmitting(true)
        try {
            const response = await apiClient.put('/admin/walk-settings', {
                workStart: values.workStart.trim(),
                workEnd: values.workEnd.trim(),
                slotMinutes: toWholeNumber(values.slotMinutes),
                staffCount: toWholeNumber(values.staffCount),
            })
            setValues(toValues(response.data))
            setNotice('Настройките са запазени. Важат за следващите резервации; вече записаните разходки не се променят.')
        } catch (error) {
            const { message, fields } = toFormError(error)
            setFormError(message)
            setErrors(fields)
        } finally {
            setSubmitting(false)
        }
    }

    return (
        <section className={`max-w-xl rounded-3xl p-6 sm:p-8 ${GLASS}`}>
            <h2 className="font-display text-2xl font-bold">Разходки</h2>
            <p className="mt-1 mb-6 text-ink/70">
                Работно време, дължина на една разходка и колко разходки могат да текат едновременно.
            </p>

            {loadError && <FormError message={loadError} />}
            {!values && !loadError && <p className="py-8 text-center text-ink/70">Зареждане…</p>}

            {values && (
                <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
                    <FormError message={formError} />
                    <Input
                        label="Начало на работния ден"
                        inputMode="numeric"
                        placeholder="09:00"
                        value={values.workStart}
                        onChange={(event) => change('workStart', event.target.value)}
                        error={errors.workStart}
                    />
                    <Input
                        label="Край на работния ден"
                        inputMode="numeric"
                        placeholder="17:00"
                        value={values.workEnd}
                        onChange={(event) => change('workEnd', event.target.value)}
                        error={errors.workEnd}
                    />
                    <Input
                        label="Дължина на една разходка (минути)"
                        inputMode="numeric"
                        value={values.slotMinutes}
                        onChange={(event) => change('slotMinutes', event.target.value)}
                        error={errors.slotMinutes}
                    />
                    <Input
                        label="Колко разходки едновременно"
                        inputMode="numeric"
                        value={values.staffCount}
                        onChange={(event) => change('staffCount', event.target.value)}
                        error={errors.staffCount}
                    />

                    {notice && (
                        <p
                            role="status"
                            className="rounded-2xl border border-white/60 bg-mint/70 px-5 py-3 font-bold"
                        >
                            {notice}
                        </p>
                    )}

                    <button type="submit" disabled={submitting} className={CTA}>
                        {submitting ? 'Запазване…' : 'Запази'}
                    </button>
                </form>
            )}
        </section>
    )
}