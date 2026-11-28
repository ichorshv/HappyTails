import { useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import Button from '../../shared/ui/Button'
import Input from '../../shared/ui/Input'
import FormError from '../auth/FormError'
import { onlyErrors, validateEmail, validateFullName, validatePassword } from '../auth/validation'

/** Form for a new staff or admin account (POST /api/admin/users). */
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
    <form
      noValidate
      onSubmit={handleSubmit}
      className="mb-6 flex flex-col gap-6 rounded-3xl bg-glass p-6 shadow-soft"
    >
      <h2 className="text-xl font-bold">Нов служител</h2>
      <FormError message={formError} />
      <Input
        label="Име и фамилия:"
        autoComplete="off"
        value={fullName}
        onChange={(event) => setFullName(event.target.value)}
        error={errors.fullName}
      />
      <Input
        label="Имейл:"
        type="email"
        autoComplete="off"
        value={email}
        onChange={(event) => setEmail(event.target.value)}
        error={errors.email}
      />
      <Input
        label="Временна парола:"
        type="password"
        autoComplete="new-password"
        value={password}
        onChange={(event) => setPassword(event.target.value)}
        error={errors.password}
      />
      <fieldset className="px-11">
        <legend className="mb-2 text-lg font-bold sm:text-2xl">Роля:</legend>
        <div className="flex gap-6">
          {[
            ['STAFF', 'Служител'],
            ['ADMIN', 'Администратор'],
          ].map(([value, label]) => (
            <label key={value} className="flex cursor-pointer items-center gap-2">
              <input
                type="radio"
                name="role"
                value={value}
                checked={role === value}
                onChange={() => setRole(value)}
              />
              {label}
            </label>
          ))}
        </div>
      </fieldset>
      <div className="flex flex-wrap items-center justify-center gap-4">
        <Button type="submit" disabled={submitting}>
          Създай
        </Button>
        <button type="button" onClick={onCancel} className="cursor-pointer font-bold underline">
          Отказ
        </button>
      </div>
    </form>
  )
}
