import { Link } from 'react-router-dom'
import { PRIMARY, SECONDARY } from './styles'

export default function StatePanel({ title, text, error = false, actions = [], className = '' }) {
  return (
    <div role={error ? 'alert' : undefined} className={`flex flex-col items-center gap-4 rounded-[28px] border border-white/70 bg-white/70 p-8 text-center shadow-soft sm:p-10 ${className}`}>
      <p className="text-xl font-bold text-deep">{title}</p>
      {text && <p className="max-w-md font-sans text-base text-deep/75">{text}</p>}
      {actions.length > 0 && (
        <div className="flex flex-col gap-3 sm:flex-row">
          {actions.map(({ label, to, onClick, secondary }) =>
            to ? (
              <Link key={label} to={to} className={secondary ? SECONDARY : PRIMARY}>
                {label}
              </Link>
            ) : (
              <button key={label} type="button" onClick={onClick} className={secondary ? SECONDARY : PRIMARY}>
                {label}
              </button>
            ),
          )}
        </div>
      )}
    </div>
  )
}
