import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import Grid from '../../shared/ui/Grid'
import PageHeader from '../../shared/ui/PageHeader'
import StatePanel from '../../shared/ui/StatePanel'
import reveal from '../../shared/ui/reveal'
import { PRIMARY, SECONDARY } from '../../shared/ui/styles'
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
  const hasFilters = Boolean(filters.species || filters.age || filters.size)

  return (
    <div className="flex flex-col gap-6 pb-16 md:gap-8">
      <PageHeader eyebrow="Каталог" title="Запознай се с тях">
        {status === 'ready'
          ? hasFilters
            ? `${total} ${total === 1 ? 'животно' : 'животни'} по избраните филтри.`
            : `${total} ${total === 1 ? 'животно чака' : 'животни чакат'} своя дом. Отвори картата, за да видиш повече.`
          : 'Кучетата и котките от приюта, които чакат своя дом.'}
      </PageHeader>

      <CatalogFilters
        values={filters}
        onChange={changeParam}
        onClear={() => setParams(new URLSearchParams())}
      />

      {status === 'error' && (
        <StatePanel error title="Каталогът не можа да се зареди." actions={[{ label: 'Опитай пак', onClick: () => setRetry((n) => n + 1) }]} />
      )}

      {status === 'loading' && !data && (
        <Grid aria-busy="true" aria-label="Зареждане">
          {Array.from({ length: 8 }, (_, i) => (
            <div
              key={i}
              className={`${CARD} flex animate-pulse flex-col items-center gap-4 rounded-[28px] border border-white/70 bg-white/60 p-4 pt-6`}
            >
              <div className="size-28 rounded-full bg-mint/80 sm:size-40" />
              <div className="h-5 w-2/3 rounded-pill bg-mint/80" />
              <div className="h-4 w-1/2 rounded-pill bg-mint/60" />
              <div className="mt-auto h-11 w-full rounded-pill bg-mint/80" />
            </div>
          ))}
        </Grid>
      )}

      {data && status !== 'error' && (
        <>
          {data.content.length === 0 ? (
            <StatePanel title="Няма животни по тези филтри." actions={[{ label: 'Изчисти филтрите', onClick: () => setParams(new URLSearchParams()) }]} />
          ) : (
            <Grid as="ul" className={status === 'loading' ? 'opacity-60 transition' : 'transition'}>
              {data.content.map((animal, index) => (
                <li key={animal.id} ref={reveal} style={{ '--i': index % 4 }} className={`${CARD} reveal-soft`}>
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
                className={SECONDARY}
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
                className={PRIMARY}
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