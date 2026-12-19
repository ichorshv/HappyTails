import { Link } from 'react-router-dom'
import greenGlow from '../../assets/auth/bg-ellipse-green.svg'
import redGlow from '../../assets/auth/bg-ellipse-red.svg'
import logo from '../../assets/auth/logo.svg'

/** Background glows, a "Към сайта" pill, and a glass card with logo, title, the form and a link to the other screen. */
export default function AuthLayout({ title, subtitle, footer, wide = false, children }) {
  return (
    <main className="relative flex min-h-svh flex-col items-center justify-center overflow-hidden bg-page px-4 py-4 font-display text-deep">
      <img
        src={greenGlow}
        alt=""
        aria-hidden="true"
        className="pointer-events-none absolute -left-[410px] -top-[395px] h-[1156px] w-[1241px] max-w-none"
      />
      <img
        src={redGlow}
        alt=""
        aria-hidden="true"
        className="pointer-events-none absolute -bottom-[410px] -right-[330px] h-[1148px] w-[1284px] max-w-none"
      />
      <Link
        to="/"
        className="relative z-10 mb-3 flex h-11 items-center gap-2 self-start rounded-pill border border-white/70 bg-white/60 px-5 font-sans text-base font-bold text-deep shadow-soft backdrop-blur-md transition hover:bg-white/90 lg:absolute lg:top-6 lg:left-6 lg:mb-0"
      >
        <svg aria-hidden="true" viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
          <path d="M19 12H5M11 18l-6-6 6-6" />
        </svg>
        Към сайта
      </Link>
      <section
        className={`relative w-full ${wide ? 'max-w-3xl' : 'max-w-lg'} rounded-[32px] border border-white/70 bg-white/80 px-6 py-6 shadow-soft backdrop-blur-xl sm:px-14`}
      >
        <div className="flex items-center justify-center gap-3">
          <img src={logo} alt="" width="143.494" height="143.494" className="size-11" />
          <h1 className="text-2xl leading-tight font-bold sm:text-3xl">{title}</h1>
        </div>
        {subtitle && <p className="mt-2 hidden text-center font-sans text-base text-deep/75 sm:block">{subtitle}</p>}
        <div className="mt-4">{children}</div>
        {footer && (
          <p className="mt-3 border-t border-deep/10 pt-2 text-center font-sans text-base text-deep/80">{footer}</p>
        )}
      </section>
    </main>
  )
}
