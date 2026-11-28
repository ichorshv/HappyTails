import { Link, NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import adminMenu from './menu'

/** Frame of the admin panel for staff and admin: top bar, menu and the current screen. */
export default function AdminLayout() {
  const { user, logout } = useAuth()
  const items = adminMenu.filter((item) => item.roles.includes(user.role))

  return (
    <div className="min-h-screen bg-page text-ink">
      <header className="border-b border-ink/10 bg-glass">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <Link to="/admin" className="text-xl font-bold">
            Happy Tails · Админ панел
          </Link>
          <div className="flex items-center gap-4 text-sm">
            <span className="hidden sm:inline">{user.fullName}</span>
            <Link to="/" className="font-bold underline">
              Към сайта
            </Link>
            <button type="button" onClick={logout} className="cursor-pointer font-bold underline">
              Изход
            </button>
          </div>
        </div>
        <nav className="mx-auto flex max-w-6xl gap-2 overflow-x-auto px-4 pb-3">
          {items.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `rounded-pill px-4 py-1.5 text-sm font-bold whitespace-nowrap transition ${
                  isActive ? 'bg-mint' : 'hover:bg-mint/60'
                }`
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  )
}
