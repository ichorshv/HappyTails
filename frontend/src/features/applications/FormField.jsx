import { useId } from 'react'
import Icon from './Icon'

/** Text field of the application form: icon on the left, optional lock on the right. */
export default function FormField({ label, icon, error, locked = false, className = '', ...props }) {
  const id = useId()
  const errorId = `${id}-error`
  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1 block text-xs font-bold text-ink">
        {label}
      </label>
      <div
        className={`flex h-11 items-center gap-3 rounded-xl border px-3 shadow-soft ${
          locked ? 'border-[#c5d3b1] bg-[#dbe5cb]/70' : 'border-white bg-white'
        } ${error ? 'ring-2 ring-danger' : 'focus-within:ring-2 focus-within:ring-ink'}`}
      >
        <Icon name={icon} className="size-4 shrink-0 text-[#4a5e2a]" />
        <input
          id={id}
          disabled={locked}
          readOnly={locked}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? errorId : undefined}
          className="min-w-0 flex-1 bg-transparent text-sm text-ink outline-none placeholder:text-ink/50 disabled:cursor-not-allowed disabled:text-ink/70"
          {...props}
        />
        {locked && <Icon name="lock" className="size-4 shrink-0 text-ink/50" />}
      </div>
      {error && (
        <p id={errorId} className="mt-1 text-xs font-bold text-danger">
          {error}
        </p>
      )}
    </div>
  )
}