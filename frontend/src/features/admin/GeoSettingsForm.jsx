import { useEffect, useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import Input from '../../shared/ui/Input'
import FormError from '../auth/FormError'
import { CTA, GLASS } from './styles'

/** "42,69" or "42.69" -> 42.69; anything that is not a number -> NaN. */
function toNumber(text) {
  const clean = String(text).trim().replace(',', '.')
  return clean === '' ? Number.NaN : Number(clean)
}

/** "Столична, Божурище" -> ['Столична', 'Божурище'] */
function toMunicipalities(text) {
  return text
    .split(',')
    .map((name) => name.trim())
    .filter(Boolean)
}

/** The same limits as the server (GeoSettingsDto), so most mistakes are caught before sending. */
function validate(values) {
  const errors = {}

  const lat = toNumber(values.shelterLat)
  if (Number.isNaN(lat)) errors.shelterLat = 'Въведете число.'
  else if (lat < -90 || lat > 90) errors.shelterLat = 'Ширината е между -90 и 90.'

  const lon = toNumber(values.shelterLon)
  if (Number.isNaN(lon)) errors.shelterLon = 'Въведете число.'
  else if (lon < -180 || lon > 180) errors.shelterLon = 'Дължината е между -180 и 180.'

  const distance = toNumber(values.maxDistanceKm)
  if (Number.isNaN(distance)) errors.maxDistanceKm = 'Въведете число.'
  else if (distance <= 0 || distance > 20000) {
    errors.maxDistanceKm = 'Разстоянието е над 0 и до 20000 km.'
  }

  const municipalities = toMunicipalities(values.allowedMunicipalities)
  if (municipalities.length > 100) {
    errors.allowedMunicipalities = 'Най-много 100 общини.'
  } else if (municipalities.some((name) => name.length > 100)) {
    errors.allowedMunicipalities = 'Името на община е до 100 знака.'
  }

  return errors
}

/** Server answer -> the texts shown in the inputs. */
function toValues(settings) {
  return {
    shelterLat: String(settings.shelterLat),
    shelterLon: String(settings.shelterLon),
    maxDistanceKm: String(settings.maxDistanceKm),
    allowedMunicipalities: settings.allowedMunicipalities.join(', '),
  }
}

/**
 * Settings of the distance rule (GET and PUT /api/admin/geo-settings, admin only):
 * where the shelter is, how far an applicant may live, and which municipalities are always allowed.
 */
export default function GeoSettingsForm() {
  const [values, setValues] = useState(null)
  const [loadError, setLoadError] = useState(null)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [notice, setNotice] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    let current = true
    apiClient
      .get('/admin/geo-settings')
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
      const response = await apiClient.put('/admin/geo-settings', {
        shelterLat: toNumber(values.shelterLat),
        shelterLon: toNumber(values.shelterLon),
        maxDistanceKm: toNumber(values.maxDistanceKm),
        allowedMunicipalities: toMunicipalities(values.allowedMunicipalities),
      })
      setValues(toValues(response.data))
      setNotice('Настройките са запазени. Важат за следващото заявление.')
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
      <h2 className="font-display text-2xl font-bold">Разстояние до приюта</h2>
      <p className="mt-1 mb-6 text-ink/70">
        Заявлението се отказва, само ако адресът е по-далеч от максималното разстояние и общината
        на кандидата не е в списъка с разрешените.
      </p>

      {loadError && <FormError message={loadError} />}
      {!values && !loadError && <p className="py-8 text-center text-ink/70">Зареждане…</p>}

      {values && (
        <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
          <FormError message={formError} />
          <Input
            label="Географска ширина на приюта"
            inputMode="decimal"
            value={values.shelterLat}
            onChange={(event) => change('shelterLat', event.target.value)}
            error={errors.shelterLat}
          />
          <Input
            label="Географска дължина на приюта"
            inputMode="decimal"
            value={values.shelterLon}
            onChange={(event) => change('shelterLon', event.target.value)}
            error={errors.shelterLon}
          />
          <Input
            label="Максимално разстояние (km)"
            inputMode="decimal"
            value={values.maxDistanceKm}
            onChange={(event) => change('maxDistanceKm', event.target.value)}
            error={errors.maxDistanceKm}
          />
          <div>
            <Input
              label="Разрешени общини"
              value={values.allowedMunicipalities}
              onChange={(event) => change('allowedMunicipalities', event.target.value)}
              error={errors.allowedMunicipalities}
            />
            <p className="mt-1 px-5 text-xs text-ink/60">
              Раздели ги със запетая, например: Столична, Божурище.
            </p>
          </div>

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