import { useState } from 'react'
import FormField from '../applications/FormField'

export default function PasswordField(props) {
  const [shown, setShown] = useState(false)
  return (
    <FormField
      icon="lock"
      type={shown ? 'text' : 'password'}
      trailing={
        <button
          type="button"
          aria-pressed={shown}
          onClick={() => setShown((value) => !value)}
          className="-mr-1 shrink-0 cursor-pointer rounded-pill px-2 py-1 font-sans text-sm font-bold text-teal hover:bg-mint/60"
        >
          {shown ? 'Скрий' : 'Покажи'}
        </button>
      }
      {...props}
    />
  )
}
