import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { toFormError } from '../../shared/apiClient'
import { useToast } from '../../shared/toast/toastContext'
import Button from '../../shared/ui/Button'
import FormField from '../applications/FormField'
import AuthLayout from './AuthLayout'
import { useAuth } from './AuthContext'
import FormError from './FormError'
import PasswordField from './PasswordField'
import { returnTo } from './returnTo'
import ReturnNotice from './ReturnNotice'
import {
  onlyErrors,
  validateEmail,
  validateFullName,
  validatePassword,
  validatePlace,
} from './validation'

export default function RegisterPage() {
  const { user, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const toast = useToast()
  const from = returnTo(location)

  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [city, setCity] = useState('')
  const [municipality, setMunicipality] = useState('')
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  if (user) {
    return <Navigate to={from} replace />
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = onlyErrors({
      fullName: validateFullName(fullName),
      email: validateEmail(email),
      password: validatePassword(password),
      city: validatePlace(city, 'Въведи град.'),
      municipality: validatePlace(municipality, 'Въведи община.'),
    })
    setErrors(found)
    setFormError(null)
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      const created = await register({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        city: city.trim(),
        municipality: municipality.trim(),
      })
      toast.success(`Здравей, ${created.fullName.split(' ')[0]}!`, 'Акаунтът е създаден.')
      navigate(from, { replace: true })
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
    <AuthLayout
      wide
      title="Създай акаунт"
      subtitle={location.state?.from ? undefined : 'С акаунт можеш да кандидатстваш за осиновяване и да запазваш разходки.'}
      footer={
        <>
          Имаш акаунт?{' '}
          <Link to="/login" state={location.state} className="inline-block py-3 font-bold text-teal hover:underline">
            Влез
          </Link>
        </>
      }
    >
      <ReturnNotice lead="Създай акаунт" />
      <form noValidate onSubmit={handleSubmit} className="grid gap-3 sm:grid-cols-2">
        {formError && (
          <div className="sm:col-span-2">
            <FormError message={formError} />
          </div>
        )}
        <FormField
          label="Име и фамилия"
          icon="user"
          autoComplete="name"
          value={fullName}
          onChange={(event) => setFullName(event.target.value)}
          error={errors.fullName}
        />
        <FormField
          label="Имейл"
          icon="mail"
          type="email"
          autoComplete="email"
          placeholder="ime@example.com"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          error={errors.email}
        />
        <FormField
          label="Град"
          icon="pin"
          autoComplete="address-level2"
          placeholder="София"
          value={city}
          onChange={(event) => setCity(event.target.value)}
          error={errors.city}
        />
        <FormField
          label="Община"
          icon="building"
          placeholder="Столична"
          value={municipality}
          onChange={(event) => setMunicipality(event.target.value)}
          error={errors.municipality}
        />
        <PasswordField
          className="sm:col-span-2"
          label="Парола"
          autoComplete="new-password"
          hint="Поне 8 знака, с буква и цифра."
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          error={errors.password}
        />
        <Button type="submit" disabled={submitting} className="mt-1 w-full sm:col-span-2">
          {submitting ? 'Създаване…' : 'Регистрация'}
        </Button>
      </form>
    </AuthLayout>
  )
}
