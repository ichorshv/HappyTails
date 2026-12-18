import { Link } from 'react-router-dom'
import logo from '../../assets/home/logo.svg'
import Container from './Container'
import NAV_LINKS from './navLinks'
import SiteNavLink from './SiteNavLink'

// Example data until the shelter gives its real contacts
const CONTACTS = {
  address: 'ул. „Примерна“ 1, София',
  phone: '+359 2 000 0000',
  email: 'info@example.com',
  hours: [
    { days: 'Пн–Пт', time: '10:00–18:00' },
    { days: 'Сб', time: '10:00–14:00' },
    { days: 'Нд', time: 'почивен ден' },
  ],
}

const HEADING = 'mb-4 text-sm font-bold tracking-wider text-deep/60 uppercase'

// On a phone a link is at least 44px tall, so it is easy to tap; on wide screens it stays text.
const LINK = 'inline-flex min-h-11 items-center underline-offset-4 transition-colors hover:text-deep hover:underline md:min-h-0'

const ICON = 'size-5 shrink-0 text-deep/60'

function LineIcon({ children }) {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" className={ICON}>
      {children}
    </svg>
  )
}

function ContactRow({ icon, children }) {
  return (
    <li className="flex items-center gap-3">
      <LineIcon>{icon}</LineIcon>
      {children}
    </li>
  )
}

function scrollToTop() {
  const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  window.scrollTo({ top: 0, behavior: calm ? 'auto' : 'smooth' })
}

/**
 * Site footer: logo, links, contacts and opening hours on a frosted card over a peach-to-coral panel.
 * While the footer scrolls into view two glows move in from the sides, meet in the middle and
 * dissolve into the panel (footer-* classes in index.css). Without that animation the glows
 * stay hidden and only the panel is shown.
 */
export default function SiteFooter() {
  return (
    <footer className="site-footer relative mt-auto pt-32 text-deep sm:pt-40">
      <div aria-hidden="true" className="footer-orb-left absolute bottom-0 left-1/2 h-full aspect-square -translate-x-[85%] rounded-full bg-peach opacity-0 blur-3xl" />
      <div aria-hidden="true" className="footer-orb-right absolute right-1/2 bottom-0 h-full aspect-square translate-x-[85%] rounded-full bg-coral opacity-0 blur-3xl" />
      {/* Solid at the bottom, fading out softly towards the top (no blur, so the bottom edge stays full) */}
      <div
        aria-hidden="true"
        className="footer-panel absolute inset-0 bg-linear-to-r from-peach to-coral [mask-image:linear-gradient(to_top,#000_55%,rgb(0_0_0/0.7)_72%,rgb(0_0_0/0.25)_88%,transparent)]"
      />

      <Container className="relative pb-6">
        <div className="rounded-[32px] border border-white/70 bg-white/45 p-6 shadow-soft backdrop-blur-2xl sm:p-10 lg:p-12">
          <div className="grid gap-10 md:grid-cols-2 lg:grid-cols-[1.5fr_1fr_1.3fr_1fr] lg:gap-12">
            <div className="md:col-span-2 lg:col-span-1">
              <div className="flex items-center gap-3 text-3xl font-bold">
                <img src={logo} alt="" width="34" height="40" />
                Happy Tails
              </div>
              <p className="mt-4 max-w-xs text-lg leading-relaxed text-deep/80">
                Приют за кучета и котки. Намери своя нов приятел и му дай дом.
              </p>
              <Link
                to="/animals"
                className="mt-6 inline-flex h-11 items-center justify-center rounded-pill bg-deep px-7 font-bold text-white transition hover:bg-deep/90 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-deep"
              >
                Виж животните
              </Link>
            </div>

            <nav aria-label="Страници">
              <h2 className={HEADING}>Сайт</h2>
              <ul className="flex flex-col gap-2 text-deep/80">
                {NAV_LINKS.map((link) => (
                  <li key={link.to}>
                    <SiteNavLink {...link} className={LINK} />
                  </li>
                ))}
              </ul>
            </nav>

            <div>
              <h2 className={HEADING}>Контакти</h2>
              <address className="not-italic">
                <ul className="flex flex-col gap-3 text-deep/80">
                  <ContactRow icon={<><path d="M12 21s7-5.6 7-11a7 7 0 1 0-14 0c0 5.4 7 11 7 11Z" /><circle cx="12" cy="10" r="2.5" /></>}>
                    <span>{CONTACTS.address}</span>
                  </ContactRow>
                  <ContactRow icon={<path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a1 1 0 0 1-1 1A15 15 0 0 1 4 5a1 1 0 0 1 1-1Z" />}>
                    <a href={`tel:${CONTACTS.phone.replaceAll(' ', '')}`} className={LINK}>
                      {CONTACTS.phone}
                    </a>
                  </ContactRow>
                  <ContactRow icon={<><rect x="3" y="5" width="18" height="14" rx="2" /><path d="m4 7 8 6 8-6" /></>}>
                    <a href={`mailto:${CONTACTS.email}`} className={LINK}>
                      {CONTACTS.email}
                    </a>
                  </ContactRow>
                </ul>
              </address>
            </div>

            <div>
              <h2 className={HEADING}>Работно време</h2>
              <dl className="flex flex-col gap-3 text-deep/80">
                {CONTACTS.hours.map(({ days, time }) => (
                  <div key={days} className="flex justify-between gap-6 border-b border-deep/10 pb-3 last:border-0 last:pb-0">
                    <dt>{days}</dt>
                    <dd className="font-semibold text-deep">{time}</dd>
                  </div>
                ))}
              </dl>
            </div>
          </div>
        </div>

        <div className="mt-5 flex items-center justify-between gap-4 px-2 text-sm text-deep/80">
          <p>© 2026 Happy Tails</p>
          <button type="button" onClick={scrollToTop} className="inline-flex min-h-11 items-center gap-2 rounded-pill px-3 underline-offset-4 hover:text-deep hover:underline focus-visible:outline-2 focus-visible:outline-deep md:min-h-0">
            Нагоре
            <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" className="size-4">
              <path d="M12 19V5m-6 6 6-6 6 6" />
            </svg>
          </button>
        </div>
      </Container>
    </footer>
  )
}
