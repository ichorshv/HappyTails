import { Navigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import adminMenu from './menu'

/**
 * /admin has no page of its own: it opens the first ready section the user may see.
 * Until a section is ready for their role, it says so.
 */
export default function AdminHome() {
  const { user } = useAuth()
  const first = adminMenu.find((item) => item.to && item.roles.includes(user.role))

  if (first) return <Navigate to={first.to} replace />

  return (
    <section className="py-16 text-center">
      <h1 className="text-3xl font-bold">Здравей, {user.fullName.split(' ')[0]}!</h1>
      <p className="mt-2 font-sans text-ink/70">Разделите за теб още се подготвят.</p>
    </section>
  )
}
