import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import glowTop from '../../assets/home/glow-top.svg'
import glowBottomLeft from '../../assets/home/glow-bottom-left.svg'
import glowBottomRight from '../../assets/home/glow-bottom-right.svg'
import logo from '../../assets/home/logo.svg'
import menuIcon from '../../assets/home/menu.png'
import { useAuth } from '../auth/AuthContext'
import adminMenu from './menu'
import { GLASS, initials } from './styles'

const ROLE_LABELS = { STAFF: 'Служител', ADMIN: 'Администратор' }

/** One item of the side menu: a link for ready screens, a dimmed row for those still to come. */
function MenuItem({ item }) {
  if (!item.to) {
    return (
      <span
        title={item.hint}
        aria-disabled="true"
        className="flex h-10 cursor-default items-center rounded-2xl px-4 text-sm font-bold text-ink/35"
      >
        {item.label}
      </span>
    )
  }
  return (
    <NavLink
      to={item.to}
      className={({ isActive }) =>
        `flex h-10 items-center rounded-2xl px-4 text-sm font-bold transition ${
          isActive ? 'bg-deep text-white shadow-soft' : 'text-deep hover:bg-white/60'
        }`
      }
    >
      {item.label}
    </NavLink>
  )
}

/**
 * Frame of the admin panel in the look of the public site (glows, frosted glass): a side menu
 * on the left with the logo, the sections and the user at the bottom, the screen on the right.
 * On phones the menu is hidden behind a button in a top bar.
 */
export default function AdminLayout() {
  const { user, logout } = useAuth()
  const items = adminMenu.filter((item) => item.roles.includes(user.role))
  const ready = items.filter((item) => item.to)
  const soon = items.filter((item) => !item.to)
  const [open, setOpen] = useState(false)

  useEffect(() => {
    if (!open) return
    const onKey = (event) => event.key === 'Escape' && setOpen(false)
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  const sidebar = (
    <div className={`flex h-full flex-col rounded-3xl p-4 font-sans ${GLASS}`}>
      <Link
        to="/admin"
        className="mb-6 flex items-center gap-2 px-2 pt-1 font-display text-lg font-bold text-deep"
      >
        <img src={logo} alt="" width="28" height="33" className="h-7 w-auto" />
        Happy Tails
        <span className="rounded-pill bg-deep/10 px-2 py-0.5 font-sans text-xs">Админ</span>
      </Link>

      <nav aria-label="Раздели" className="flex flex-1 flex-col gap-1 overflow-y-auto">
        {ready.map((item) => (
          <MenuItem key={item.label} item={item} />
        ))}
        {soon.length > 0 && (
          <>
            <p className="mt-5 mb-1 px-4 text-xs font-bold tracking-wide text-ink/45 uppercase">
              Скоро
            </p>
            {soon.map((item) => (
              <MenuItem key={item.label} item={item} />
            ))}
          </>
        )}
      </nav>

      <div className="mt-4 border-t border-deep/10 pt-4">
        <div className="flex items-center gap-3 px-2">
          <span
            aria-hidden="true"
            className="flex size-10 shrink-0 items-center justify-center rounded-full bg-deep text-sm font-bold text-white"
          >
            {initials(user.fullName)}
          </span>
          <span className="min-w-0">
            <span className="block truncate text-sm font-bold text-deep">{user.fullName}</span>
            <span className="block text-xs text-ink/60">{ROLE_LABELS[user.role]}</span>
          </span>
        </div>
        <div className="mt-3 grid grid-cols-2 gap-2">
          <Link
            to="/"
            className="flex h-11 items-center justify-center rounded-pill bg-white/60 text-sm font-bold text-deep transition hover:bg-white/80"
          >
            Към сайта
          </Link>
          <button
            type="button"
            onClick={logout}
            className="flex h-11 cursor-pointer items-center justify-center rounded-pill bg-white/60 text-sm font-bold text-danger transition hover:bg-white/80"
          >
            Изход
          </button>
        </div>
      </div>
    </div>
  )

  return (
    <div className="relative min-h-screen overflow-clip bg-paper font-display text-deep">
      <div aria-hidden="true" className="pointer-events-none fixed inset-0">
        <img
          src={glowTop}
          alt=""
          width="1473"
          height="913"
          className="absolute -top-[661px] left-1/2 max-w-none -translate-x-1/2"
        />
        <img
          src={glowBottomRight}
          alt=""
          width="1000"
          height="951"
          className="absolute -right-[620px] -bottom-[560px] max-w-none"
        />
        <img
          src={glowBottomLeft}
          alt=""
          width="1000"
          height="951"
          className="absolute -bottom-[580px] -left-[640px] max-w-none"
        />
      </div>

      {/* Phones: a top bar with the logo and a button that opens the menu */}
      <header
        className={`sticky top-3 z-40 mx-3 mt-3 flex items-center justify-between rounded-pill px-4 py-2 font-sans lg:hidden ${GLASS}`}
      >
        <Link to="/admin" className="flex items-center gap-2 font-display font-bold">
          <img src={logo} alt="" width="28" height="33" className="h-6 w-auto" />
          Happy Tails
        </Link>
        <button
          type="button"
          aria-label={open ? 'Затвори менюто' : 'Отвори менюто'}
          aria-expanded={open}
          aria-controls="admin-sidebar"
          onClick={() => setOpen((value) => !value)}
          className="flex size-10 cursor-pointer items-center justify-center rounded-full hover:bg-white/60"
        >
          <img src={menuIcon} alt="" className="size-5" />
        </button>
      </header>

      {open && (
        <button
          type="button"
          aria-hidden="true"
          tabIndex={-1}
          onClick={() => setOpen(false)}
          className="fixed inset-0 z-40 cursor-default bg-deep/20 lg:hidden"
        />
      )}

      <div className="relative flex gap-6 p-3 lg:p-6">
        <aside
          id="admin-sidebar"
          // A click on any link in the menu closes it on phones
          onClick={(event) => event.target.closest('a') && setOpen(false)}
          className={`fixed inset-y-3 left-3 z-50 w-64 transition-transform lg:sticky lg:top-6 lg:z-auto lg:h-[calc(100vh-3rem)] lg:translate-x-0 ${
            open ? 'translate-x-0' : '-translate-x-[calc(100%+1rem)]'
          }`}
        >
          {sidebar}
        </aside>

        <main className="min-w-0 flex-1 py-4 lg:py-2">
          <div className="mx-auto max-w-6xl">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  )
}
