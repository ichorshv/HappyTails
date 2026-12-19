import { Link } from 'react-router-dom'

import { EYEBROW, PRIMARY, SECONDARY } from '../shared/ui/styles'

export default function NotFoundPage() {
  return (
    <div className="flex min-h-[60svh] flex-col items-center justify-center gap-6 py-16 text-center">
      <p className={EYEBROW}>Грешка 404</p>
      <h1 className="text-5xl leading-tight font-bold text-balance text-deep sm:text-6xl">Тази страница е избягала</h1>
      <p className="max-w-md font-sans text-lg text-deep/80">
        Адресът не съществува или е преместен. Върни се към началото или разгледай животните, които търсят дом.
      </p>
      <div className="flex flex-col gap-3 sm:flex-row">
        <Link to="/animals" className={PRIMARY}>
          Виж животните
        </Link>
        <Link to="/" className={SECONDARY}>
          Към началото
        </Link>
      </div>
    </div>
  )
}
