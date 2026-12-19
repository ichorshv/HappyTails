import { PRIMARY } from './styles'

export default function Button({ children, type = 'button', className = '', ...props }) {
  return (
    <button
      type={type}
      className={`${PRIMARY} min-w-40 ${className}`}
      {...props}
    >
      {children}
    </button>
  )
}
