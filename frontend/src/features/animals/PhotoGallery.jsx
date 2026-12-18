import { useEffect, useRef, useState } from 'react'
import AnimalIcon from './AnimalIcon'
import { STATUS } from './labels'

const ROUND_BUTTON =
  'flex size-10 cursor-pointer items-center justify-center rounded-full bg-white/70 text-deep shadow-soft backdrop-blur-md transition hover:bg-white focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal'

function Lightbox({ photos, index, name, onGo, onClose }) {
  const dialogRef = useRef(null)
  const count = photos.length

  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog.open) dialog.showModal()
    const previous = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.body.style.overflow = previous
    }
  }, [])

  function handleKeyDown(event) {
    if (event.key === 'ArrowLeft' && count > 1) onGo(-1)
    if (event.key === 'ArrowRight' && count > 1) onGo(1)
  }

  return (
    <dialog
      ref={dialogRef}
      aria-label={`${name} – снимки`}
      onClose={onClose}
      onKeyDown={handleKeyDown}
      className="m-0 h-svh max-h-none w-screen max-w-none bg-transparent p-0 text-white backdrop:bg-deep/90"
    >
      <div onClick={(event) => event.target === event.currentTarget && onClose()} className="relative flex size-full items-center justify-center p-4 sm:p-14">
        <img src={photos[index]} alt={`${name} – снимка ${index + 1} от ${count}`} className="max-h-full max-w-full rounded-2xl object-contain shadow-soft" />

        <button type="button" aria-label="Затвори" onClick={onClose} className={`absolute top-4 right-4 ${ROUND_BUTTON}`}>
          <svg aria-hidden="true" viewBox="0 0 24 24" className="size-5" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round">
            <path d="M6 6l12 12M18 6 6 18" />
          </svg>
        </button>

        {count > 1 && (
          <>
            <button type="button" aria-label="Предишна снимка" onClick={() => onGo(-1)} className={`absolute top-1/2 left-3 -translate-y-1/2 sm:left-5 ${ROUND_BUTTON}`}>
              <AnimalIcon name="chevron-left" />
            </button>
            <button type="button" aria-label="Следваща снимка" onClick={() => onGo(1)} className={`absolute top-1/2 right-3 -translate-y-1/2 sm:right-5 ${ROUND_BUTTON}`}>
              <AnimalIcon name="chevron-right" />
            </button>
            <p aria-hidden="true" className="absolute bottom-4 left-1/2 -translate-x-1/2 rounded-pill bg-white/15 px-4 py-1.5 font-sans text-sm font-bold backdrop-blur-md">
              {index + 1} / {count}
            </p>
          </>
        )}
      </div>
    </dialog>
  )
}

/** The big photo with the name on a glass label, arrows and a row of thumbnails; a click opens the photo full screen. */
export default function PhotoGallery({ name, status, photos }) {
  const [index, setIndex] = useState(0)
  const [zoomed, setZoomed] = useState(false)
  const count = photos.length
  const go = (step) => setIndex((current) => (current + step + count) % count)

  return (
    <div className="flex flex-col gap-3">
      <div className="relative aspect-[4/3] overflow-hidden rounded-[24px] border-4 border-white/80 bg-linear-to-br from-mint to-peach/40 shadow-soft">
        {count > 0 ? (
          <button
            type="button"
            aria-label="Увеличи снимката"
            onClick={() => setZoomed(true)}
            className="absolute inset-0 cursor-zoom-in focus-visible:outline-2 focus-visible:-outline-offset-4 focus-visible:outline-teal"
          >
            <img src={photos[index]} alt={`${name} – снимка ${index + 1} от ${count}`} className="size-full object-cover" />
          </button>
        ) : (
          <div className="absolute inset-0 flex items-center justify-center">
            <AnimalIcon name="paw" className="mb-16 size-24 text-teal/25" />
          </div>
        )}

        {count > 0 && (
          <span aria-hidden="true" className="pointer-events-none absolute top-3 right-3 flex size-10 items-center justify-center rounded-full bg-white/70 text-deep shadow-soft backdrop-blur-md">
            <svg viewBox="0 0 24 24" className="size-5" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M14 4h6v6M10 20H4v-6M20 4l-7 7M4 20l7-7" />
            </svg>
          </span>
        )}

        {count > 1 && (
          <>
            <button type="button" aria-label="Предишна снимка" onClick={() => go(-1)} className={`absolute top-1/2 left-3 -translate-y-1/2 ${ROUND_BUTTON}`}>
              <AnimalIcon name="chevron-left" />
            </button>
            <button type="button" aria-label="Следваща снимка" onClick={() => go(1)} className={`absolute top-1/2 right-3 -translate-y-1/2 ${ROUND_BUTTON}`}>
              <AnimalIcon name="chevron-right" />
            </button>
          </>
        )}

        <div className="pointer-events-none absolute bottom-3 left-3 max-w-[85%] rounded-[20px] border border-white/70 bg-white/55 px-4 py-3 backdrop-blur-md sm:max-w-[70%] sm:px-5">
          <h1 className="line-clamp-2 text-3xl leading-tight font-bold break-words text-deep sm:text-5xl">{name}</h1>
          <span
            className={`mt-1 inline-flex items-center gap-2 rounded-pill bg-white/90 px-3 py-1 font-sans text-xs font-bold whitespace-nowrap ${
              status === 'AVAILABLE' ? 'text-leaf' : 'text-peach'
            }`}
          >
            <span className={`size-2 rounded-full ${status === 'AVAILABLE' ? 'bg-leaf' : 'bg-peach'}`} />
            {STATUS[status]}
          </span>
        </div>
      </div>

      {count > 1 && (
        <ul className="flex flex-wrap gap-2">
          {photos.map((photo, i) => (
            <li key={photo}>
              <button
                type="button"
                aria-label={`Снимка ${i + 1}`}
                aria-current={i === index}
                onClick={() => setIndex(i)}
                className={`block size-16 cursor-pointer overflow-hidden rounded-2xl border-2 transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal sm:size-20 ${
                  i === index ? 'border-teal shadow-soft' : 'border-white/80 opacity-70 hover:opacity-100'
                }`}
              >
                <img src={photo} alt="" loading="lazy" className="size-full object-cover" />
              </button>
            </li>
          ))}
        </ul>
      )}

      {zoomed && <Lightbox photos={photos} index={index} name={name} onGo={go} onClose={() => setZoomed(false)} />}
    </div>
  )
}
