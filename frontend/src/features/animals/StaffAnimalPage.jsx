import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import Modal from '../../shared/ui/Modal'
import { DANGER } from '../../shared/ui/styles'
import FormError from '../auth/FormError'
import { CTA, GLASS, SMALL_BUTTON } from '../admin/styles'
import AnimalSteps from './AnimalSteps'
import StaffAnimalForm from './StaffAnimalForm'
import StaffAnimalPhotos from './StaffAnimalPhotos'
import StaffStatusBadge from './StaffStatusBadge'
import { deleteAnimal, fetchStaffAnimal, publishAnimal, unpublishAnimal } from './api'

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

function StatusCard({ animal, dirty, onPublish, onHide, onDelete }) {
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
        {animal.status === 'AVAILABLE' && (
          <button type="button" onClick={onHide} className={`${SMALL_BUTTON} mt-2 w-full text-danger`}>
            Скрий от каталога
          </button>
        )}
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
      <button type="button" onClick={onDelete} className={`${SMALL_BUTTON} mt-2 w-full text-danger`}>
        Изтрий черновата
      </button>
    </section>
  )
}

function EditAnimal({ initial }) {
  const location = useLocation()
  const [animal, setAnimal] = useState(initial)
  const [dirty, setDirty] = useState(false)
  const navigate = useNavigate()
  const toast = useToast()
  const [confirming, setConfirming] = useState(false)
  const [publishing, setPublishing] = useState(false)
  const [publishError, setPublishError] = useState(null)
  const [hideConfirming, setHideConfirming] = useState(false)
  const [hiding, setHiding] = useState(false)
  const [hideError, setHideError] = useState(null)
  const [deleteConfirming, setDeleteConfirming] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState(null)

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

  async function handleHide() {
    setHiding(true)
    setHideError(null)
    try {
      const hidden = await unpublishAnimal(animal.id)
      setAnimal(hidden)
      setHideConfirming(false)
      toast.success('Животното е скрито', `${hidden.name} вече не е в каталога. Можете да го публикувате отново.`)
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch (error) {
      setHideError(toFormError(error).message)
    } finally {
      setHiding(false)
    }
  }

  async function handleDelete() {
    setDeleting(true)
    setDeleteError(null)
    try {
      await deleteAnimal(animal.id)
      toast.success('Черновата е изтрита', `${animal.name} е премахнато завинаги.`)
      navigate('/admin/animals', { replace: true })
    } catch (error) {
      setDeleteError(toFormError(error).message)
      setDeleting(false)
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
          {!draft && (
            <StatusCard
              animal={animal}
              dirty={dirty}
              onPublish={() => setConfirming(true)}
              onHide={() => {
                setHideError(null)
                setHideConfirming(true)
              }}
            />
          )}
          <div id="animal-photos" className="scroll-mt-6">
            <StaffAnimalPhotos
              animalId={animal.id}
              photos={animal.photos}
              onChange={(photos) => setAnimal((previous) => ({ ...previous, photos }))}
            />
          </div>
          {draft && (
            <StatusCard
              animal={animal}
              dirty={dirty}
              onPublish={() => setConfirming(true)}
              onDelete={() => {
                setDeleteError(null)
                setDeleteConfirming(true)
              }}
            />
          )}
        </div>
        <div className="lg:order-1">
          <StaffAnimalForm animal={animal} onSaved={handleSaved} onDirtyChange={setDirty} />
        </div>
      </div>

      <Modal
        open={deleteConfirming}
        onClose={() => setDeleteConfirming(false)}
        title="Изтриване на черновата"
        className="max-w-[30rem]"
      >
        {deleteConfirming && (
          <>
            <p>
              <strong>{animal.name}</strong> ще бъде изтрито завинаги заедно със снимките му. Това не
              може да се върне.
            </p>
            <p className="mt-3 text-sm text-ink/70">
              Животно със заявления не може да се изтрие.
            </p>
            <div className="mt-6">
              <FormError message={deleteError} />
            </div>
            <div className="flex flex-wrap items-center gap-4">
              <button type="button" disabled={deleting} onClick={handleDelete} className={DANGER}>
                {deleting ? 'Изтриване…' : 'Изтрий завинаги'}
              </button>
              <button
                type="button"
                onClick={() => setDeleteConfirming(false)}
                className="min-h-11 cursor-pointer px-2 font-bold underline"
              >
                Отказ
              </button>
            </div>
          </>
        )}
      </Modal>

      <Modal
        open={hideConfirming}
        onClose={() => setHideConfirming(false)}
        title="Скриване от каталога"
        className="max-w-[30rem]"
      >
        {hideConfirming && (
          <>
            <p>
              <strong>{animal.name}</strong> ще изчезне от каталога и страницата му няма да се отваря.
              Данните и снимките остават, а животното може да се публикува отново.
            </p>
            <p className="mt-3 text-sm text-ink/70">
              Скриването не е възможно, докато има заявления в ход.
            </p>
            <div className="mt-6">
              <FormError message={hideError} />
            </div>
            <div className="flex flex-wrap items-center gap-4">
              <button type="button" disabled={hiding} onClick={handleHide} className={DANGER}>
                {hiding ? 'Скриване…' : 'Скрий от каталога'}
              </button>
              <button
                type="button"
                onClick={() => setHideConfirming(false)}
                className="min-h-11 cursor-pointer px-2 font-bold underline"
              >
                Отказ
              </button>
            </div>
          </>
        )}
      </Modal>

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

export default function StaffAnimalPage() {
  const { id } = useParams()
  const [retry, setRetry] = useState(0)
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
