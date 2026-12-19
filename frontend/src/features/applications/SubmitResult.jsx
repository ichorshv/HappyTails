import { Link } from 'react-router-dom'
import { CARD, PRIMARY, SECONDARY } from '../../shared/ui/styles'

const MESSAGES = {
  YOUR_TURN: 'Дойде твоят ред! Ще получиш имейл с подробности как да запишеш час за разходка.',
  WAITING: 'Влезе в опашката. Ще получиш имейл с позицията си и ще те уведомим, когато дойде твоят ред.',
  SUBMITTED: 'Не успяхме да проверим адреса веднага. Заявлението е прието и ще бъде проверено автоматично. Ще те уведомим по имейл.',
}

/** Shown after the server accepted the application. */
export default function SubmitResult({ result }) {
  return (
    <div className={`${CARD} mx-auto my-8 flex min-h-[40vh] w-full max-w-3xl flex-col items-center justify-center gap-4 p-8 text-center sm:p-10`}>
      <h1 className="text-3xl font-bold text-deep">Заявлението е подадено</h1>
      {result.id && <p className="text-lg font-bold text-deep">Номер на заявлението: #{result.id}</p>}
      <p className="max-w-xl font-sans text-base text-deep/80">{MESSAGES[result.status] ?? 'Ще получиш имейл за всяка промяна.'}</p>
      <div className="mt-2 flex flex-col gap-3 sm:flex-row">
        <Link to="/applications/my" className={PRIMARY}>
          Моите заявления
        </Link>
        <Link to="/animals" className={SECONDARY}>
          Към животните
        </Link>
      </div>
    </div>
  )
}
