import { Link } from 'react-router-dom'

const MESSAGES = {
  YOUR_TURN: 'Вашият ред е! Ще получите имейл с подробности как да запишете час за разходка.',
  WAITING: 'Влязохте в опашката. Ще получите имейл с позицията си и ще ви уведомим, когато дойде вашият ред.',
  SUBMITTED: 'Не успяхме да проверим адреса веднага. Заявлението е прието и ще бъде проверено автоматично. Ще ви уведомим по имейл.',
}

/** Shown after the server accepted the application. */
export default function SubmitResult({ result }) {
  return (
    <div className="flex min-h-[40vh] flex-col items-center justify-center gap-4 rounded-[32px] bg-white/60 p-8 text-center shadow-soft">
      <h1 className="text-3xl font-bold text-deep">Заявлението е подадено</h1>
      {result.id && <p className="text-lg font-bold">Номер на заявлението: #{result.id}</p>}
      <p className="max-w-xl text-ink">{MESSAGES[result.status] ?? 'Ще получите имейл за всяка промяна.'}</p>
      <Link to="/animals" className="font-bold underline">
        Към животните
      </Link>
    </div>
  )
}