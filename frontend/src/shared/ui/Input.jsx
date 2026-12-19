import { useId } from 'react'

const TONES = {
  glass: { label: 'text-sm', input: 'bg-white/50 shadow-soft' },
  solid: { label: 'text-base', input: 'border border-deep/25 bg-white' },
}

export default function Input({ label, error, className = '', tone = 'glass', ...props }) {
  const id = useId()
  const errorId = `${id}-error`
  const look = TONES[tone]
  return (
    <div className={className}>
      <label htmlFor={id} className={`mb-1 block px-5 font-bold text-ink ${look.label}`}>
        {label}
      </label>
      <input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className={`h-10 w-full rounded-pill px-5 text-base text-ink outline-none focus-visible:ring-2 focus-visible:ring-ink ${look.input} ${error ? 'ring-2 ring-danger' : ''}`}
        {...props}
      />
      {error && (
        <p id={errorId} className="mt-1 px-5 text-sm font-bold text-danger">
          {error}
        </p>
      )}
    </div>
  )
}
