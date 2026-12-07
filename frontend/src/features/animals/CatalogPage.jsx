import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import Grid from '../../shared/ui/Grid'
import AnimalCard from './AnimalCard'
import CatalogFilters from './CatalogFilters'
import { fetchCatalog } from './api'

const CARD = 'col-span-2 md:col-span-4 lg:col-span-3'

/**
 * Public catalog: /animals?species=DOG&age=PUPPY&size=SMALL&page=0.
 * The filters live in the address, so a filtered list can be shared and "back" works.
 */
export default function CatalogPage() {
  const [params, setParams] = useSearchParams()
  const filters = {
    species: params.get('species') ?? '',
    age: params.get('age') ?? '',
    size: params.get('size') ?? '',
  }
  const page = Number(params.get('page') ?? 0)

  // The answer remembers for which address it was loaded; another address means "loading"
  const query = params.toString()
  const [retry, setRetry] = useState(0)
  const key = `${query}#${retry}`
  const [result, setResult] = useState({ key: null, status: 'loading', data: null })

  useEffect(() => {
    let active = true
    fetchCatalog(query)
      .then((data) => active && setResult({ key, status: 'ready', data }))
      .catch(() => active && setResult({ key, status: 'error', data: null }))
    return () => {
      active = false
    }
  }, [query, key])

  function changeParam(name, value) {
    const next = new URLSearchParams(params)
    if (value === '' || value == null) next.delete(name)
    else next.set(name, value)
    // A new filter starts again from the first page
    if (name !== 'page') next.delete('page')
    setParams(next)
  }

  function goToPage(number) {
    changeParam('page', number === 0 ? '' : String(number))
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const status = result.key === key ? result.status : 'loading'
  // While the next page loads, the previous cards stay (a little faded)
  const data = result.data
  const total = data?.totalElements ?? 0

  return (
    <div className="flex flex-col gap-6 pb-16 md:gap-8">
      <header className="flex flex-col gap-2 pt-4 md:pt-8">
        <p className="font-sans text-sm font-bold text-teal">Каталог</p>
        <h1 className="text-4xl leading-tight font-extrabold text-deep md:text-5xl">Запознай се с тях</h1>
        <p className="max-w-2xl font-sans text-lg text-deep/80">
          {status === 'ready'
            ? `${total} ${total === 1 ? 'животно чака' : 'животни чакат'} своя дом. Отвори картата, за да видиш повече.`
            : 'Кучетата и котките от приюта, които чакат своя дом.'}
        </p>
      </header>

      <CatalogFilters values={filters} onChange={changeParam} />

      {status === 'error' && (
        <div role="alert" className="flex flex-col items-center gap-4 rounded-[28px] border border-white/70 bg-white/70 p-10 text-center shadow-soft">
          <p className="text-xl font-bold text-deep">Каталогът не можа да се зареди.</p>
          <button
            type="button"
            onClick={() => setRetry((n) => n + 1)}
            className="h-11 cursor-pointer rounded-pill bg-teal px-8 font-sans font-bold text-white shadow-soft hover:bg-deep"
          >
            Опитай пак
          </button>
        </div>
      )}

      {status === 'loading' && !data && (
        <Grid aria-busy="true" aria-label="Зареждане">
          {Array.from({ length: 8 }, (_, i) => (
            <div key={i} className={`${CARD} h-72 animate-pulse rounded-[28px] bg-white/60 sm:h-96`} />
          ))}
        </Grid>
      )}

      {data && status !== 'error' && (
        <>
          {data.content.length === 0 ? (
            <div className="flex flex-col items-center gap-4 rounded-[28px] border border-white/70 bg-white/70 p-10 text-center shadow-soft">
              <p className="text-xl font-bold text-deep">Няма животни по тези филтри.</p>
              <button
                type="button"
                onClick={() => setParams(new URLSearchParams())}
                className="h-11 cursor-pointer rounded-pill bg-mint px-8 font-sans font-bold text-deep shadow-soft hover:bg-teal hover:text-white"
              >
                Покажи всички
              </button>
            </div>
          ) : (
            <Grid as="ul" className={status === 'loading' ? 'opacity-60 transition' : 'transition'}>
              {data.content.map((animal) => (
                <li key={animal.id} className={CARD}>
                  <AnimalCard animal={animal} />
                </li>
              ))}
            </Grid>
          )}

          {data.totalPages > 1 && (
            <nav aria-label="Страници" className="flex items-center justify-center gap-3 font-sans">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => goToPage(page - 1)}
                className="h-11 cursor-pointer rounded-pill border border-white/70 bg-white/70 px-6 font-bold text-deep shadow-soft hover:bg-mint disabled:cursor-not-allowed disabled:opacity-40"
              >
                Назад
              </button>
              <span className="px-2 text-sm font-bold text-deep/70">
                Страница {page + 1} от {data.totalPages}
              </span>
              <button
                type="button"
                disabled={page + 1 >= data.totalPages}
                onClick={() => goToPage(page + 1)}
                className="h-11 cursor-pointer rounded-pill bg-teal px-6 font-bold text-white shadow-soft hover:bg-deep disabled:cursor-not-allowed disabled:opacity-40"
              >
                Напред
              </button>
            </nav>
          )}
        </>
      )}
    </div>
  )
}