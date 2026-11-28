import { useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import Input from '../../shared/ui/Input'
import FormError from '../auth/FormError'
import { CTA } from './styles'
import { onlyErrors, validateEmail, validateFullName, validatePassword } from '../auth/validation'

const ROLES = [
  ['STAFF', 'Служител'],
  ['ADMIN', 'Администратор'],
]

/**
 * Form for a new staff or admin account (POST /api/admin/users). It opens in a modal,
 * so it has no frame of its own.
 */
export default function StaffForm({ onCreated, onCancel }) {
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState('STAFF')
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    const found = onlyErrors({
      fullName: validateFullName(fullName),
      email: validateEmail(email),
      password: validatePassword(password),
    })
    setErrors(found)
    setFormError(null)
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      const response = await apiClient.post('/admin/users', {
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        role,
      })
      onCreated(response.data)
    } catch (error) {
      const { message, fields } = toFormError(error)
      if (error?.response?.data?.code === 'AUTH_EMAIL_TAKEN') {
        setErrors({ email: message })
      } else {
        setFormError(message)
        setErrors(fields)
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
      <FormError message={formError} />
      <Input
        label="Име и фамилия"
        autoComplete="off"
        value={fullName}
        onChange={(event) => setFullName(event.target.value)}
        error={errors.fullName}
      />
      <Input
        label="Имейл"
        type="email"
        autoComplete="off"
        value={email}
        onChange={(event) => setEmail(event.target.value)}
        error={errors.email}
      />
      <Input
        label="Временна парола"
        type="password"
        autoComplete="new-password"
        value={password}
        onChange={(event) => setPassword(event.target.value)}
        error={errors.password}
      />
      <fieldset>
        <legend className="mb-1 px-5 text-sm font-bold">Роля</legend>
        <div className="flex rounded-pill border border-white/60 bg-white/50 p-1 shadow-soft backdrop-blur-xl">
          {ROLES.map(([value, label]) => (
            <label
              key={value}
              className={`flex h-9 flex-1 cursor-pointer items-center justify-center rounded-pill text-sm font-bold transition has-focus-visible:ring-2 has-focus-visible:ring-ink ${
                role === value ? 'bg-deep/75 text-white' : 'hover:bg-white/50'
              }`}
            >
              <input
                type="radio"
                name="role"
                value={value}
                checked={role === value}
                onChange={() => setRole(value)}
                className="sr-only"
              />
              {label}
            </label>
          ))}
        </div>
      </fieldset>
      <p className="px-5 text-xs text-ink/60">
        Служителят влиза с тази парола. Кандидати не се създават оттук, те се регистрират сами.
      </p>
      <div className="flex flex-wrap items-center gap-4">
        <button type="submit" disabled={submitting} className={`${CTA} flex-1`}>
          {submitting ? 'Създаване…' : 'Създай'}
        </button>
        <button
          type="button"
          onClick={onCancel}
          className="cursor-pointer px-2 font-bold underline"
        >
          Отказ
        </button>
      </div>
    </form>
  )
}
