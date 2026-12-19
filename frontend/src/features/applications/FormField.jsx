import { useId } from 'react'
import Icon from './Icon'

/** Text field of the application form: icon on the left, optional lock on the right. */
export default function FormField({ label, icon, error, hint, trailing, locked = false, className = '', ...props }) {
  const id = useId()
  const errorId = `${id}-error`
  const hintId = `${id}-hint`
  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1 block px-1 font-sans text-sm font-bold text-deep">
        {label}
      </label>
      <div
        className={`flex h-11 items-center gap-3 rounded-2xl border px-4 ${
          locked ? 'border-deep/10 bg-mint/60' : 'border-deep/15 bg-white'
        } ${error ? 'ring-2 ring-danger' : 'focus-within:ring-2 focus-within:ring-leaf'}`}
      >
        <Icon name={icon} className="size-4 shrink-0 text-teal" />
        <input
          id={id}
          disabled={locked}
          readOnly={locked}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? errorId : hint ? hintId : undefined}
          className="min-w-0 flex-1 bg-transparent font-sans text-base text-deep outline-none placeholder:text-deep/45 disabled:cursor-not-allowed disabled:text-deep/70"
          {...props}
        />
        {trailing}
        {locked && <Icon name="lock" className="size-4 shrink-0 text-ink/50" />}
      </div>
      {error ? (
        <p id={errorId} className="mt-1 px-1 font-sans text-sm font-bold text-danger">
          {error}
        </p>
      ) : (
        hint && (
          <p id={hintId} className="mt-1 px-1 font-sans text-sm text-deep/60">
            {hint}
          </p>
        )
      )}
    </div>
  )
}