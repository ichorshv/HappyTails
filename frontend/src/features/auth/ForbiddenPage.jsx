import { Link } from 'react-router-dom'
import { EYEBROW, PRIMARY } from '../../shared/ui/styles'

export default function ForbiddenPage() {
  return (
    <main className="flex min-h-svh flex-col items-center justify-center gap-6 bg-paper px-4 py-16 text-center font-display text-deep">
      <p className={EYEBROW}>Грешка 403</p>
      <h1 className="max-w-xl text-4xl leading-tight font-bold text-balance sm:text-5xl">Нямаш достъп</h1>
      <p className="max-w-md font-sans text-lg text-deep/80">Тази страница не е достъпна за твоя профил.</p>
      <Link to="/" className={PRIMARY}>
        Към началото
      </Link>
    </main>
  )
}
