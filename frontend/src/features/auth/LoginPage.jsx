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
import { onlyErrors } from './validation'

export default function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const toast = useToast()
  const from = returnTo(location)

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  if (user) {
    return <Navigate to={from} replace />
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = onlyErrors({
      email: email.trim() ? null : 'Въведи имейл.',
      password: password ? null : 'Въведи парола.',
    })
    setErrors(found)
    setFormError(null)
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      const signedIn = await login(email.trim(), password)
      toast.success(`Здравей, ${signedIn.fullName.split(' ')[0]}!`, 'Влизането е успешно.')
      navigate(from, { replace: true })
    } catch (error) {
      const { message, fields } = toFormError(error)
      setFormError(message)
      setErrors(fields)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout
      title="Влез в профила си"
      subtitle={location.state?.from ? undefined : 'Следи заявленията и разходките си на едно място.'}
      footer={
        <>
          Нямаш акаунт?{' '}
          <Link to="/register" state={location.state} className="inline-block py-3 font-bold text-teal hover:underline">
            Регистрирай се
          </Link>
        </>
      }
    >
      <ReturnNotice lead="Влез" />
      <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-3">
        <FormError message={formError} />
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
        <PasswordField
          label="Парола"
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          error={errors.password}
        />
        <Button type="submit" disabled={submitting} className="mt-1 w-full">
          {submitting ? 'Влизане…' : 'Вход'}
        </Button>
      </form>
    </AuthLayout>
  )
}
