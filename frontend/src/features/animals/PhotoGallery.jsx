import { useState } from 'react'
import AnimalIcon from './AnimalIcon'
import { STATUS } from './labels'

/** The big photo with the name on a glass label, dots and arrows to go through the photos. */
export default function PhotoGallery({ name, status, photos }) {
  const [index, setIndex] = useState(0)
  const count = photos.length
  const go = (step) => setIndex((current) => (current + step + count) % count)

  return (
    <div className="relative aspect-[4/3] overflow-hidden rounded-[24px] border-4 border-white/80 bg-linear-to-br from-mint to-peach/40 shadow-soft">
      {count > 0 ? (
        <img src={photos[index]} alt={`${name} – снимка ${index + 1} от ${count}`} className="absolute inset-0 size-full object-cover" />
      ) : (
        <div className="absolute inset-0 flex items-center justify-center">
          <AnimalIcon name="paw" className="mb-16 size-24 text-teal/25" />
        </div>
      )}

      {count > 1 && (
        <>
          <button
            type="button"
            aria-label="Предишна снимка"
            onClick={() => go(-1)}
            className="absolute top-1/2 left-3 flex size-10 -translate-y-1/2 cursor-pointer items-center justify-center rounded-full bg-white/70 text-deep shadow-soft backdrop-blur-md hover:bg-white"
          >
            <AnimalIcon name="chevron-left" />
          </button>
          <button
            type="button"
            aria-label="Следваща снимка"
            onClick={() => go(1)}
            className="absolute top-1/2 right-3 flex size-10 -translate-y-1/2 cursor-pointer items-center justify-center rounded-full bg-white/70 text-deep shadow-soft backdrop-blur-md hover:bg-white"
          >
            <AnimalIcon name="chevron-right" />
          </button>
          <div className="absolute right-4 bottom-4 flex gap-1.5">
            {photos.map((photo, i) => (
              <button
                key={photo}
                type="button"
                aria-label={`Снимка ${i + 1}`}
                aria-current={i === index}
                onClick={() => setIndex(i)}
                className={`h-2.5 cursor-pointer rounded-full transition-all ${i === index ? 'w-8 bg-white' : 'w-2.5 bg-white/60'}`}
              />
            ))}
          </div>
        </>
      )}

      <div className="absolute bottom-3 left-3 max-w-[85%] rounded-[20px] border border-white/70 bg-white/55 px-4 py-3 backdrop-blur-md sm:max-w-[70%] sm:px-5">
        <h1 className="line-clamp-2 text-3xl leading-tight font-extrabold break-words text-deep sm:text-5xl">{name}</h1>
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
  )
}