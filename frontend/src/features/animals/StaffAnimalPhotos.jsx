import { useRef, useState } from 'react'
import { toFormError } from '../../shared/apiClient'
import Modal from '../../shared/ui/Modal'
import FormError from '../auth/FormError'
import { GLASS, SMALL_BUTTON } from '../admin/styles'
import AnimalIcon from './AnimalIcon'
import { useToast } from '../../shared/toast/toastContext'
import { deletePhoto, uploadPhotos } from './api'

// The same limits as the server (docs/api/animals.md, section 8)
const MAX_PHOTOS = 10
const MAX_BYTES = 5 * 1024 * 1024
const TYPES = ['image/jpeg', 'image/png', 'image/webp']

/** Checks the chosen files before sending; returns a message or null. */
function checkFiles(files, existing) {
  if (existing + files.length > MAX_PHOTOS) {
    return `Едно животно може да има най-много ${MAX_PHOTOS} снимки.`
  }
  const wrongType = files.find((file) => !TYPES.includes(file.type))
  if (wrongType) return `„${wrongType.name}“ не е снимка във формат JPEG, PNG или WebP.`
  const tooLarge = files.find((file) => file.size > MAX_BYTES)
  if (tooLarge) return `Снимката „${tooLarge.name}“ е по-голяма от 5 MB.`
  return null
}

/**
 * Photos of a saved animal: upload (several at once) and delete. They are saved right away,
 * apart from the form. The first photo is the main one in the catalog.
 */
export default function StaffAnimalPhotos({ animalId, photos, onChange }) {
  const inputRef = useRef(null)
  const toast = useToast()
  const [uploading, setUploading] = useState(false)
  const [error, setError] = useState(null)
  const [deleting, setDeleting] = useState(null)
  const [busyUrl, setBusyUrl] = useState(null)
  const full = photos.length >= MAX_PHOTOS

  async function handleFiles(event) {
    const files = Array.from(event.target.files ?? [])
    // Let the same file be chosen again after an error
    event.target.value = ''
    if (files.length === 0) return
    const problem = checkFiles(files, photos.length)
    setError(problem)
    if (problem) return

    setUploading(true)
    try {
      const saved = await uploadPhotos(animalId, files)
      onChange([...photos, ...saved.map((photo) => photo.url)])
      toast.success(saved.length === 1 ? 'Снимката е добавена' : `${saved.length} снимки са добавени`)
    } catch (uploadError) {
      setError(toFormError(uploadError, 'Снимките не бяха качени. Опитайте отново.').message)
    } finally {
      setUploading(false)
    }
  }

  async function handleDelete(url) {
    setDeleting(null)
    setBusyUrl(url)
    setError(null)
    try {
      await deletePhoto(animalId, url)
      onChange(photos.filter((photo) => photo !== url))
      toast.success('Снимката е изтрита')
    } catch (deleteError) {
      setError(toFormError(deleteError).message)
    } finally {
      setBusyUrl(null)
    }
  }

  return (
    <section className={`rounded-3xl p-5 sm:p-7 ${GLASS}`}>
      <div className="flex items-baseline justify-between gap-4">
        <h2 className="font-display text-xl font-bold">Снимки</h2>
        <span className="text-sm text-ink/60">
          {photos.length}/{MAX_PHOTOS}
        </span>
      </div>
      <p className="mt-1 mb-5 text-sm text-ink/70">
        JPEG, PNG или WebP, до 5 MB. Първата снимка е главната в каталога.
      </p>

      <FormError message={error} />

      <ul className="grid grid-cols-3 gap-3">
        {photos.map((url, index) => (
          <li key={url} className="group relative aspect-square">
            <img
              src={url}
              alt={`Снимка ${index + 1}`}
              className={`size-full rounded-2xl object-cover shadow-sm ${
                busyUrl === url ? 'opacity-40' : ''
              }`}
            />
            {index === 0 && (
              <span className="absolute bottom-1.5 left-1.5 rounded-pill bg-deep/80 px-2 py-0.5 text-[0.6875rem] font-bold text-white">
                Главна
              </span>
            )}
            <button
              type="button"
              aria-label={`Изтрий снимка ${index + 1}`}
              disabled={busyUrl !== null}
              onClick={() => setDeleting(url)}
              className="absolute top-1.5 right-1.5 flex size-10 cursor-pointer items-center justify-center rounded-full bg-white/90 text-lg leading-none text-danger shadow-sm transition hover:bg-white disabled:cursor-default"
            >
              ×
            </button>
          </li>
        ))}

        {!full && (
          <li className="aspect-square">
            <button
              type="button"
              disabled={uploading}
              onClick={() => inputRef.current.click()}
              className="flex size-full cursor-pointer flex-col items-center justify-center gap-1 rounded-2xl border-2 border-dashed border-teal/40 bg-white/40 text-sm font-bold text-teal transition hover:bg-white/70 disabled:cursor-wait"
            >
              {uploading ? (
                'Качване…'
              ) : (
                <>
                  <span aria-hidden="true" className="text-2xl leading-none">
                    +
                  </span>
                  Добави
                </>
              )}
            </button>
          </li>
        )}
      </ul>

      {photos.length === 0 && (
        <p className="mt-4 flex items-center gap-2 text-sm text-ink/70">
          <AnimalIcon name="paw" className="size-4 text-teal" />
          Без снимка картата в каталога показва само иконка.
        </p>
      )}

      <input
        ref={inputRef}
        type="file"
        multiple
        accept={TYPES.join(',')}
        onChange={handleFiles}
        className="sr-only"
        tabIndex={-1}
        aria-hidden="true"
      />

      <Modal
        open={deleting !== null}
        onClose={() => setDeleting(null)}
        title="Изтриване на снимка"
        className="max-w-[30rem]"
      >
        {deleting && (
          <>
            <img src={deleting} alt="" className="h-40 w-full rounded-2xl object-cover" />
            <p className="mt-4">Снимката ще бъде изтрита завинаги.</p>
            <div className="mt-8 flex flex-wrap items-center gap-4">
              <button
                type="button"
                onClick={() => handleDelete(deleting)}
                className="inline-flex h-11 cursor-pointer items-center rounded-pill bg-danger px-7 font-bold text-white shadow-soft transition hover:bg-danger/90"
              >
                Изтрий
              </button>
              <button
                type="button"
                onClick={() => setDeleting(null)}
                className={`${SMALL_BUTTON} border-0 bg-transparent underline`}
              >
                Отказ
              </button>
            </div>
          </>
        )}
      </Modal>
    </section>
  )
}
