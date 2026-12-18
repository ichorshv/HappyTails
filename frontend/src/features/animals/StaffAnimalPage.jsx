import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import Modal from '../../shared/ui/Modal'
import FormError from '../auth/FormError'
import { CTA, GLASS, SMALL_BUTTON } from '../admin/styles'
import AnimalSteps from './AnimalSteps'
import StaffAnimalForm from './StaffAnimalForm'
import StaffAnimalPhotos from './StaffAnimalPhotos'
import StaffStatusBadge from './StaffStatusBadge'
import { fetchStaffAnimal, publishAnimal } from './api'

const CARD = `rounded-3xl p-5 sm:p-7 ${GLASS}`

const STATUS_TEXT = {
  AVAILABLE: 'Животното е в каталога и може да се кандидатства за него.',
  RESERVED: 'Има одобрено заявление. Статусът се сменя от опашката със заявления.',
  ADOPTED: 'Животното е осиновено. Остава в каталога като осиновено.',
}

function BackLink() {
  return (
    <Link
      to="/admin/animals"
      className="inline-flex min-h-11 items-center gap-1 text-sm font-bold text-teal hover:underline"
    >
      ← Всички животни
    </Link>
  )
}

/** "Publish" for a draft, or what the current status means for the others. */
function Check({ done, optional, children }) {
  return (
    <li className="flex items-center gap-2 text-sm">
      <span
        aria-hidden="true"
        className={`flex size-5 shrink-0 items-center justify-center rounded-full text-xs font-bold ${
          done ? 'bg-teal text-white' : 'border border-deep/25 text-transparent'
        }`}
      >
        ✓
      </span>
      <span className={done ? 'font-bold' : 'text-ink/70'}>
        {children}
        {!done && optional && ' (препоръчително)'}
      </span>
    </li>
  )
}

function StatusCard({ animal, dirty, onPublish }) {
  if (animal.status !== 'DRAFT') {
    return (
      <section className={CARD}>
        <div className="flex items-center justify-between gap-3">
          <h2 className="font-display text-xl font-bold">Статус</h2>
          <StaffStatusBadge status={animal.status} />
        </div>
        <p className="mt-3 text-sm text-ink/70">{STATUS_TEXT[animal.status]}</p>
        <Link
          to={`/animals/${animal.id}`}
          target="_blank"
          className={`${SMALL_BUTTON} mt-4 w-full`}
        >
          Виж в каталога ↗
        </Link>
      </section>
    )
  }
  return (
    <section className={CARD}>
      <div className="flex items-center justify-between gap-3">
        <h2 className="font-display text-xl font-bold">Публикуване</h2>
        <StaffStatusBadge status="DRAFT" />
      </div>
      <p className="mt-3 text-sm text-ink/70">
        Черновата не се вижда в каталога. След публикуване животното става свободно за
        осиновяване.
      </p>
      <ul className="mt-4 flex flex-col gap-2">
        <Check done>Данните са запазени</Check>
        <Check done={animal.photos.length > 0} optional>
          Добавена снимка
        </Check>
      </ul>
      <button
        type="button"
        disabled={dirty}
        onClick={onPublish}
        className={`${CTA} mt-5 w-full`}
      >
        Публикувай в каталога
      </button>
      {dirty && (
        <p className="mt-2 text-center text-sm font-bold text-ink/70">
          Първо запазете промените.
        </p>
      )}
    </section>
  )
}

/** A saved animal: the form, its photos and publishing. */
function EditAnimal({ initial }) {
  const location = useLocation()
  const [animal, setAnimal] = useState(initial)
  const [dirty, setDirty] = useState(false)
  const navigate = useNavigate()
  const toast = useToast()
  const [confirming, setConfirming] = useState(false)
  const [publishing, setPublishing] = useState(false)
  const [publishError, setPublishError] = useState(null)

  const draft = animal.status === 'DRAFT'

  const arrival = location.state
  const announced = useRef(false)
  useEffect(() => {
    if (arrival?.notice && !announced.current) {
      announced.current = true
      toast.success(arrival.notice.title, arrival.notice.text)
      navigate(`${location.pathname}${location.search}`, { replace: true, state: { focus: arrival.focus } })
    }
    if (arrival?.focus === 'photos') {
      document.getElementById('animal-photos')?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }
  }, [arrival, toast, navigate, location.pathname, location.search])

  function handleSaved(saved) {
    setAnimal(saved)
    toast.success('Промените са запазени')
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  async function handlePublish() {
    setPublishing(true)
    setPublishError(null)
    try {
      const published = await publishAnimal(animal.id)
      setAnimal(published)
      setConfirming(false)
      toast.success('Животното е публикувано', `${published.name} вече е в каталога.`)
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch (error) {
      setPublishError(toFormError(error).message)
    } finally {
      setPublishing(false)
    }
  }

  return (
    <>
      <div className="flex flex-wrap items-center gap-3">
        <h1 className="font-display text-3xl font-bold break-words sm:text-4xl">{animal.name}</h1>
        <StaffStatusBadge status={animal.status} />
      </div>
      <p className="mt-1 mb-6 text-ink/70">
        Данни, медицински статус, изисквания към дома и снимки.
      </p>

      {draft && <AnimalSteps current={animal.photos.length === 0 ? 1 : 2} />}


      <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_21.25rem]">
        <div className="flex flex-col gap-6 lg:sticky lg:top-6 lg:order-2">
          {!draft && <StatusCard animal={animal} dirty={dirty} onPublish={() => setConfirming(true)} />}
          <div id="animal-photos" className="scroll-mt-6">
            <StaffAnimalPhotos
              animalId={animal.id}
              photos={animal.photos}
              onChange={(photos) => setAnimal((previous) => ({ ...previous, photos }))}
            />
          </div>
          {draft && <StatusCard animal={animal} dirty={dirty} onPublish={() => setConfirming(true)} />}
        </div>
        <div className="lg:order-1">
          <StaffAnimalForm animal={animal} onSaved={handleSaved} onDirtyChange={setDirty} />
        </div>
      </div>

      <Modal
        open={confirming}
        onClose={() => setConfirming(false)}
        title="Публикуване"
        className="max-w-[30rem]"
      >
        {confirming && (
          <>
            <p>
              <strong>{animal.name}</strong> ще се появи в каталога като свободно за осиновяване.
            </p>
            {animal.photos.length === 0 && (
              <p className="mt-3 rounded-2xl bg-peach/20 px-4 py-3 text-sm font-bold">
                Животното още няма снимка. Може да я добавите и по-късно.
              </p>
            )}
            <div className="mt-6">
              <FormError message={publishError} />
            </div>
            <div className="flex flex-wrap items-center gap-4">
              <button type="button" disabled={publishing} onClick={handlePublish} className={CTA}>
                {publishing ? 'Публикуване…' : 'Публикувай'}
              </button>
              <button
                type="button"
                onClick={() => setConfirming(false)}
                className="min-h-11 cursor-pointer px-2 font-bold underline"
              >
                Отказ
              </button>
            </div>
          </>
        )}
      </Modal>
    </>
  )
}

/** A new animal: only the form; photos and publishing come after it is saved. */
function NewAnimal() {
  const navigate = useNavigate()

  function handleSaved(saved) {
    navigate(`/admin/animals/${saved.id}`, {
      replace: true,
      state: { notice: { title: 'Черновата е създадена', text: 'Следващата стъпка: добавете снимки.' }, focus: 'photos' },
    })
  }

  return (
    <>
      <h1 className="font-display text-3xl font-bold sm:text-4xl">Ново животно</h1>
      <p className="mt-1 mb-6 text-ink/70">
        Запазва се като чернова. След това добавяте снимки и го публикувате в каталога.
      </p>
      <AnimalSteps current={0} />
      <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_21.25rem]">
        {/* On phones the form comes first: photos can only be added after it is saved */}
        <div>
          <StaffAnimalForm onSaved={handleSaved} />
        </div>
        <section className={`${CARD} lg:sticky lg:top-6`}>
          <h2 className="font-display text-xl font-bold">Снимки</h2>
          <p className="mt-2 text-sm text-ink/70">
            Веднага след запис на черновата ще можете да добавите снимки. Животното се вижда в каталога
            едва след публикуване.
          </p>
        </section>
      </div>
    </>
  )
}

/** /admin/animals/new and /admin/animals/{id} in the admin panel. */
export default function StaffAnimalPage() {
  const { id } = useParams()
  const [retry, setRetry] = useState(0)
  // The animal together with the id it was loaded for, so another id shows "Зареждане…"
  const [result, setResult] = useState(null)
  const query = `${id}#${retry}`

  useEffect(() => {
    if (!id) return
    let current = true
    fetchStaffAnimal(id)
      .then((data) => current && setResult({ query, data, error: null }))
      .catch((error) => current && setResult({ query, data: null, error }))
    return () => {
      current = false
    }
  }, [id, query])

  let content
  if (!id) {
    content = <NewAnimal />
  } else if (result?.query !== query) {
    content = <p className="py-12 text-center text-ink/70">Зареждане…</p>
  } else if (result.error) {
    const status = result.error.response?.status
    const notFound = status === 404 || status === 400
    content = (
      <div className={`${CARD} mt-6 text-center`}>
        <FormError
          message={notFound ? 'Животното не е намерено.' : toFormError(result.error).message}
        />
        {!notFound && (
          <button
            type="button"
            onClick={() => setRetry((value) => value + 1)}
            className={SMALL_BUTTON}
          >
            Опитай пак
          </button>
        )}
      </div>
    )
  } else {
    content = <EditAnimal key={result.data.id} initial={result.data} />
  }

  return (
    <section className="font-sans">
      <div className="mb-4">
        <BackLink />
      </div>
      {content}
    </section>
  )
}
