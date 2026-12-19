import { Link, isRouteErrorResponse, useRouteError } from 'react-router-dom'
import { EYEBROW, PRIMARY, SECONDARY } from '../shared/ui/styles'

export default function ErrorPage() {
  const error = useRouteError()
  const notFound = isRouteErrorResponse(error) && error.status === 404

  return (
    <main className="flex min-h-svh flex-col items-center justify-center gap-6 bg-paper px-4 py-16 text-center font-display text-deep">
      <p className={EYEBROW}>{notFound ? 'Грешка 404' : 'Нещо се обърка'}</p>
      <h1 className="max-w-xl text-4xl leading-tight font-bold text-balance sm:text-5xl">
        {notFound ? 'Тази страница е избягала' : 'Страницата не можа да се покаже'}
      </h1>
      <p className="max-w-md font-sans text-lg text-deep/80">
        {notFound ? 'Адресът не съществува или е преместен.' : 'Опитай да я заредиш отново. Ако пак не стане, върни се към началото.'}
      </p>
      <div className="flex flex-col gap-3 sm:flex-row">
        {!notFound && (
          <button type="button" onClick={() => window.location.reload()} className={PRIMARY}>
            Опитай пак
          </button>
        )}
        <Link to="/" className={notFound ? PRIMARY : SECONDARY}>
          Към началото
        </Link>
      </div>
    </main>
  )
}
