import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Button from '../../shared/ui/Button'
import { useAuth } from '../auth/AuthContext'
import { fetchAnimal } from './api'
import AnimalPanel from './AnimalPanel'
import PersonalStep from './PersonalStep'
import StepIndicator from './StepIndicator'
import { validatePersonal } from './validation'

const LAST_STEP = 3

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
  // Prefilled from the account; the applicant can edit it for this application.
  const [form, setForm] = useState({
    phone: user.phone ?? '',
    city: user.city ?? '',
    municipality: user.municipality ?? '',
    street: user.street ?? '',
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

  const goNext = () => {
    if (step === 1) {
      const found = validatePersonal(form)
      setErrors(found)
      if (Object.keys(found).length > 0) return
    }
    setStep(step + 1)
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

  return (
    <section className="rounded-[40px] bg-[linear-gradient(135deg,#8ea85f_0%,#dfe9d2_45%,#f3f3f3_70%,#e3b07f_100%)] p-4 shadow-soft md:p-6">
      <div className="grid gap-4 lg:grid-cols-[96px_minmax(0,1fr)_320px] lg:gap-6">
        <StepIndicator current={step} onSelect={setStep} />

        <div className="rounded-[32px] bg-white/30 p-5 shadow-soft backdrop-blur-sm md:p-8">
          <h1 className="mb-6 text-center text-3xl font-bold text-deep">Формуляр за осиновяване</h1>

          {step === 1 && <PersonalStep user={user} form={form} errors={errors} onChange={updateForm} />}
          {/* Temporary content: steps 2 and 3 come in the next commits */}
          {step > 1 && <p className="min-h-64 text-deep">Стъпка {step}</p>}

          <div className="mt-6 flex justify-between gap-4">
            <Button onClick={() => setStep(step - 1)} disabled={step === 1}>
              Назад
            </Button>
            <Button onClick={goNext} disabled={step === LAST_STEP}>
              Напред
            </Button>
          </div>
        </div>

        <AnimalPanel animal={animal} />
      </div>
    </section>
  )
}