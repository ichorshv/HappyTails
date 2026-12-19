import logo from '../../assets/home/logo.svg'
import Container from './Container'
import NAV_LINKS from './navLinks'
import SiteNavLink from './SiteNavLink'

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

const HEADING = 'mb-3 text-xs font-bold tracking-wider text-deep/60 uppercase'

const LINK = 'inline-flex min-h-11 items-center underline-offset-4 transition-colors hover:text-deep hover:underline md:min-h-0'

const ICON = 'size-4 shrink-0 text-deep/60'

function LineIcon({ children }) {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" className={ICON}>
      {children}
    </svg>
  )
}

function ContactRow({ icon, children }) {
  return (
    <li className="flex items-center gap-2.5">
      <LineIcon>{icon}</LineIcon>
      {children}
    </li>
  )
}

function scrollToTop() {
  const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  window.scrollTo({ top: 0, behavior: calm ? 'auto' : 'smooth' })
}

export default function SiteFooter() {
  return (
    <footer className="site-footer relative mt-auto pt-16 text-deep sm:pt-20">
      <div aria-hidden="true" className="footer-orb-left absolute bottom-0 left-1/2 h-full aspect-square -translate-x-[85%] rounded-full bg-peach opacity-0 blur-3xl" />
      <div aria-hidden="true" className="footer-orb-right absolute right-1/2 bottom-0 h-full aspect-square translate-x-[85%] rounded-full bg-coral opacity-0 blur-3xl" />
      <div
        aria-hidden="true"
        className="footer-panel absolute inset-0 bg-linear-to-r from-peach to-coral [mask-image:linear-gradient(to_top,#000_55%,rgb(0_0_0/0.7)_72%,rgb(0_0_0/0.25)_88%,transparent)]"
      />

      <Container className="relative pb-4">
        <div className="rounded-[28px] border border-white/70 bg-white/45 px-5 py-6 shadow-soft backdrop-blur-2xl sm:px-8 lg:py-7">
          <div className="grid grid-cols-2 gap-x-6 gap-y-6 md:grid-cols-3 lg:grid-cols-[1.4fr_0.8fr_1.4fr_1fr] lg:gap-x-10">
            <div className="col-span-2 md:col-span-3 lg:col-span-1">
              <div className="flex items-center gap-2.5 text-2xl font-bold">
                <img src={logo} alt="" width="26" height="31" />
                Happy Tails
              </div>
              <p className="mt-3 max-w-xs text-base leading-relaxed text-deep/80">
                Приют за кучета и котки. Намери своя нов приятел и му дай дом.
              </p>
            </div>

            <nav aria-label="Страници">
              <h2 className={HEADING}>Сайт</h2>
              <ul className="flex flex-col text-deep/80 md:gap-1.5">
                {NAV_LINKS.map((link) => (
                  <li key={link.to}>
                    <SiteNavLink {...link} className={LINK} />
                  </li>
                ))}
              </ul>
            </nav>

            <div className="order-last col-span-2 md:order-none md:col-span-1">
              <h2 className={HEADING}>Контакти</h2>
              <address className="not-italic">
                <ul className="flex flex-col text-deep/80 md:gap-2">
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
              <dl className="flex flex-col gap-1.5 text-sm text-deep/80 md:text-base">
                {CONTACTS.hours.map(({ days, time }) => (
                  <div key={days} className="flex justify-between gap-3 md:gap-4">
                    <dt>{days}</dt>
                    <dd className="font-semibold text-deep">{time}</dd>
                  </div>
                ))}
              </dl>
            </div>
          </div>

          <div className="mt-6 flex items-center justify-between gap-4 border-t border-deep/10 pt-3 text-sm text-deep/80">
            <p>© 2026 Happy Tails</p>
            <button type="button" onClick={scrollToTop} className="inline-flex min-h-11 items-center gap-2 rounded-pill px-3 underline-offset-4 hover:text-deep hover:underline focus-visible:outline-2 focus-visible:outline-deep md:min-h-0">
              Нагоре
              <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" className="size-4">
                <path d="M12 19V5m-6 6 6-6 6 6" />
              </svg>
            </button>
          </div>
        </div>
      </Container>
    </footer>
  )
}
