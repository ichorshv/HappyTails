import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { toFormError } from '../../shared/apiClient'
import { CTA, GLASS } from '../admin/styles'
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

const STEP_TITLES = { 1: 'Лични данни', 2: 'Дом', 3: 'Опит и мотивация' }

/** Like the site's glass, but more opaque so the form stays easy to read over the glows. */
const FORM_CARD =
  'border border-white/80 bg-white/80 shadow-[inset_0_1px_0_0_rgb(255_255_255/0.8),0_8px_32px_-8px_rgb(1_55_64/0.25)] backdrop-blur-[48px]'

/** Secondary button next to the green call-to-action: white glass pill. */
const BACK_BUTTON =
  'inline-flex h-11 cursor-pointer items-center justify-center rounded-pill border border-deep/15 bg-white px-6 font-sans font-bold text-deep transition hover:border-deep/30 disabled:cursor-not-allowed disabled:opacity-50'

// Validation of each step: "Напред" checks the current step, sending checks all of them.
const STEP_VALIDATORS = { 1: validatePersonal, 2: validateHome, 3: validateExperience }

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
  consent: 3,
}

// First step that has one of the given fields; the last step if none is known.
function firstStepWithError(fields) {
  const steps = fields.map((field) => STEP_OF_FIELD[field]).filter(Boolean)
  return steps.length > 0 ? Math.min(...steps) : LAST_STEP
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
    // The steps can be opened in any order, so check all of them before sending.
    const found = Object.assign({}, ...Object.values(STEP_VALIDATORS).map((validate) => validate(form)))
    setErrors(found)
    setFormError(null)
    if (Object.keys(found).length > 0) {
      setStep(firstStepWithError(Object.keys(found)))
      return
    }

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
      } else if (Object.keys(fieldErrors).length > 0) {
        setStep(firstStepWithError(Object.keys(fieldErrors)))
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (animalState === 'missing' || animalState === 'error') {
    return (
      <div className="flex min-h-[50vh] flex-col items-center justify-center gap-4 text-center">
        <p className="text-xl font-bold text-deep">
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
    // Three cards: steps, the form, the animal; the two side cards are centred next to the form.
    <section className="mx-auto w-full max-w-6xl pb-12">
      <div className="grid gap-4 lg:grid-cols-[96px_minmax(0,1fr)_264px] lg:gap-6">
        <div className="order-2 lg:order-none lg:self-center">
          <StepIndicator current={step} onSelect={changeStep} onBack={() => changeStep(step - 1)} />
        </div>

        <div className={`order-3 flex flex-col rounded-3xl p-5 md:px-8 md:py-6 lg:order-none ${FORM_CARD}`}>
          <header className="mb-4 text-center">
            <p className="font-sans text-sm font-bold text-teal">
              Стъпка {step} от {LAST_STEP} · {STEP_TITLES[step]}
            </p>
            <h1 className="mt-1 text-3xl font-bold text-deep">Формуляр за осиновяване</h1>
          </header>

          {formError && (
            <p role="alert" className="mb-4 rounded-2xl bg-danger/10 px-5 py-3 text-center font-sans font-bold text-danger">
              {formError}
            </p>
          )}

          {/* All steps sit in the same cell, so the card keeps the height of the tallest one and
              nothing around it jumps when the step changes; only the current step is visible. */}
          <div className="mb-5 grid">
            {[
              <PersonalStep key={1} user={user} form={form} errors={errors} onChange={updateForm} />,
              <HomeStep key={2} form={form} errors={errors} onChange={updateForm} />,
              <ExperienceStep key={3} form={form} errors={errors} onChange={updateForm} />,
            ].map((content, index) => {
              const current = index + 1 === step
              return (
                <div
                  key={index}
                  inert={!current}
                  aria-hidden={!current}
                  className={`col-start-1 row-start-1 ${current ? '' : 'invisible'}`}
                >
                  {content}
                </div>
              )
            })}
          </div>

          <div className="mt-auto flex justify-between gap-4 border-t border-deep/10 pt-5">
            <button
              type="button"
              onClick={() => changeStep(step - 1)}
              disabled={step === 1 || submitting}
              className={`${BACK_BUTTON} min-w-32`}
            >
              Назад
            </button>
            {step < LAST_STEP ? (
              <button type="button" onClick={goNext} className={`${CTA} min-w-32`}>
                Напред
              </button>
            ) : (
              <button type="button" onClick={submit} disabled={submitting} className={`${CTA} min-w-32`}>
                {submitting ? 'Изпращане…' : 'Изпрати заявката'}
              </button>
            )}
          </div>
        </div>

        <div className={`order-1 rounded-[32px] p-3 lg:order-none lg:self-center ${GLASS}`}>
          <AnimalPanel animal={animal} />
        </div>
      </div>
    </section>
  )
}