import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { toFormError } from '../../shared/apiClient'
import Button from '../../shared/ui/Button'
import { useAuth } from '../auth/AuthContext'
import { fetchAnimal, submitApplication } from './api'
import AnimalPanel from './AnimalPanel'
import ExperienceStep from './ExperienceStep'
import HomeStep from './HomeStep'
import PersonalStep from './PersonalStep'
import StepIndicator from './StepIndicator'
import SubmitResult from './SubmitResult'
import { buildPayload, validateExperience, validateHome, validatePersonal } from './validation'

const LAST_STEP = 3

// Validation that must pass before the applicant can leave a step.
const STEP_VALIDATORS = { 1: validatePersonal, 2: validateHome }

// Which step a field lives on (used to jump back when the server rejects a field).
const STEP_OF_FIELD = {
  phone: 1,
  city: 1,
  municipality: 1,
  street: 1,
  housingType: 2,
  hasYard: 2,
  hasChildrenUnder6: 2,
  hasCats: 2,
  hasDogs: 2,
  hoursAlonePerDay: 2,
  hasExperience: 3,
  motivation: 3,
}

// The server rejects the address itself with these codes.
const ADDRESS_CODES = ['ADDRESS_NOT_FOUND', 'TOO_FAR']

/** Adoption form: /applications/new?animalId=5 */
export default function ApplicationFormPage() {
  const [params] = useSearchParams()
  const animalId = params.get('animalId')
  const { user } = useAuth()

  const [animal, setAnimal] = useState(null)
  // loading | ready | missing | error
  const [animalState, setAnimalState] = useState(animalId ? 'loading' : 'missing')
  const [step, setStep] = useState(1)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [submitting, setSubmitting] = useState(false)
  const [result, setResult] = useState(null)
  // Prefilled from the account; the applicant can edit it for this application.
  const [form, setForm] = useState({
    phone: user.phone ?? '',
    city: user.city ?? '',
    municipality: user.municipality ?? '',
    street: user.street ?? '',
    housingType: 'APARTMENT',
    hasYard: false,
    hasChildrenUnder6: false,
    hasCats: false,
    hasDogs: false,
    hoursAlonePerDay: null,
    hasExperience: null,
    motivation: '',
    consent: false,
  })

  useEffect(() => {
    if (!animalId) return undefined
    let cancelled = false
    fetchAnimal(animalId)
      .then((found) => {
        if (cancelled) return
        setAnimal(found)
        setAnimalState(found ? 'ready' : 'missing')
      })
      .catch(() => {
        if (!cancelled) setAnimalState('error')
      })
    return () => {
      cancelled = true
    }
  }, [animalId])

  const updateForm = (field, value) => {
    setForm((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: undefined }))
  }

  const changeStep = (next) => {
    setFormError(null)
    setStep(next)
  }

  const goNext = () => {
    const found = STEP_VALIDATORS[step]?.(form) ?? {}
    setErrors(found)
    if (Object.keys(found).length > 0) return
    changeStep(step + 1)
  }

  const submit = async () => {
    const found = validateExperience(form)
    setErrors(found)
    setFormError(null)
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      setResult(await submitApplication(buildPayload(animalId, form)))
    } catch (error) {
      const { message, fields } = toFormError(error)
      // The server may name fields like "answers.hoursAlonePerDay"; keep only the last part.
      const fieldErrors = Object.fromEntries(Object.entries(fields).map(([key, text]) => [key.split('.').pop(), text]))
      setErrors(fieldErrors)
      setFormError(message)
      if (ADDRESS_CODES.includes(error?.response?.data?.code)) {
        setStep(1)
      } else {
        const steps = Object.keys(fieldErrors)
          .map((field) => STEP_OF_FIELD[field])
          .filter(Boolean)
        if (steps.length > 0) setStep(Math.min(...steps))
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (animalState === 'missing' || animalState === 'error') {
    return (
      <div className="flex min-h-[50vh] flex-col items-center justify-center gap-4 text-center">
        <p className="text-xl font-bold">
          {animalState === 'missing'
            ? 'Не открихме животното, за което искате да кандидатствате.'
            : 'Не успяхме да заредим животното. Опитайте отново.'}
        </p>
        <Link to="/animals" className="font-bold underline">
          Към животните
        </Link>
      </div>
    )
  }

  if (result) {
    return <SubmitResult result={result} />
  }

  return (
    <section className="rounded-[40px] bg-[linear-gradient(135deg,#7f9a4e_0%,#a9bd7e_30%,#dfe9d2_58%,#f3f3f3_72%,#e3b07f_100%)] p-4 shadow-soft md:p-6">
      <div className="grid gap-4 lg:grid-cols-[96px_minmax(0,1fr)_320px] lg:gap-6">
        <StepIndicator current={step} onSelect={changeStep} onBack={() => changeStep(step - 1)} />

        <div className="rounded-[32px] border border-white/40 bg-white/15 p-5 shadow-soft backdrop-blur-sm md:p-8">
          <h1 className="mb-6 text-center text-3xl font-bold text-white drop-shadow-[0_2px_4px_rgba(0,0,0,0.3)]">
            Формуляр за осиновяване
          </h1>

          {formError && (
            <p role="alert" className="mb-6 rounded-[24px] bg-white/70 px-5 py-3 text-center font-bold text-danger">
              {formError}
            </p>
          )}

          {step === 1 && <PersonalStep user={user} form={form} errors={errors} onChange={updateForm} />}
          {step === 2 && <HomeStep form={form} errors={errors} onChange={updateForm} />}
          {step === 3 && <ExperienceStep form={form} errors={errors} onChange={updateForm} />}

          <div className="mt-6 flex justify-between gap-4">
            <Button onClick={() => changeStep(step - 1)} disabled={step === 1 || submitting}>
              Назад
            </Button>
            {step < LAST_STEP ? (
              <Button onClick={goNext}>Напред</Button>
            ) : (
              <Button onClick={submit} disabled={submitting}>
                {submitting ? 'Изпращане…' : 'Изпрати заявката'}
              </Button>
            )}
          </div>
        </div>

        <AnimalPanel animal={animal} />
      </div>
    </section>
  )
}