import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import PageHeader from '../../shared/ui/PageHeader'
import StatePanel from '../../shared/ui/StatePanel'
import { PRIMARY, SECONDARY } from '../../shared/ui/styles'
import { fetchMyApplications } from '../applications/api'
import { fetchMyWalks } from './api'
import buildFeed from './buildFeed'

const TONES = {
  action: { dot: 'bg-teal', card: 'border-teal/30 bg-linear-to-r from-mint/70 via-white/70 to-white/60 backdrop-blur-xl' },
  info: { dot: 'bg-peach', card: 'border-white/70 bg-white/60 backdrop-blur-xl' },
  done: { dot: 'bg-deep/30', card: 'border-white/70 bg-white/45 backdrop-blur-xl' },
}

function FeedItem({ item }) {
  const tone = TONES[item.tone]
  return (
    <li className={`flex flex-col gap-4 rounded-[24px] border p-5 shadow-soft sm:flex-row sm:items-center sm:justify-between ${tone.card}`}>
      <div className="flex min-w-0 items-start gap-4">
        <span aria-hidden="true" className={`mt-2 size-2.5 shrink-0 rounded-full ${tone.dot}`} />
        <div className="min-w-0">
          <h3 className="text-xl font-bold text-balance text-deep">{item.title}</h3>
          <p className="mt-1 font-sans text-base text-deep/75">{item.text}</p>
        </div>
      </div>
      <Link to={item.to} className={`${item.tone === 'action' ? PRIMARY : SECONDARY} shrink-0`}>
        {item.label}
      </Link>
    </li>
  )
}

function SummaryLink({ to, title, text }) {
  return (
    <Link
      to={to}
      className="group flex flex-col gap-1 rounded-[24px] border border-white/70 bg-white/55 p-5 shadow-soft backdrop-blur-xl transition hover:-translate-y-0.5 hover:bg-white/75 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal"
    >
      <span className="text-xl font-bold text-deep">{title}</span>
      <span className="font-sans text-base text-deep/70">{text}</span>
      <span aria-hidden="true" className="mt-2 font-sans text-sm font-bold text-teal transition group-hover:translate-x-1">
        Отвори →
      </span>
    </Link>
  )
}

function plural(count, one, many) {
  return `${count} ${count === 1 ? one : many}`
}

export default function AccountPage() {
  const { user } = useAuth()
  const [state, setState] = useState({ status: 'loading', applications: [], walks: [], loadedAt: 0 })
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    Promise.all([fetchMyApplications(), fetchMyWalks()])
      .then(([applications, walks]) => {
        if (active) setState({ status: 'ready', applications: Array.isArray(applications) ? applications : [], walks, loadedAt: Date.now() })
      })
      .catch(() => active && setState({ status: 'error', applications: [], walks: [], loadedAt: 0 }))
    return () => {
      active = false
    }
  }, [retry])

  const { status, applications, walks, loadedAt } = state
  const feed = useMemo(() => (status === 'ready' ? buildFeed(applications, walks, loadedAt) : []), [status, applications, walks, loadedAt])
  const firstName = user.fullName?.split(' ')[0] ?? ''
  const activeCount = applications.filter((application) => ['SUBMITTED', 'WAITING', 'YOUR_TURN', 'WALK_SCHEDULED'].includes(application.status)).length
  const hasOpenItems = feed.some((item) => item.tone !== 'done')
  const upcomingWalks = feed.filter((item) => item.key.startsWith('walk-')).length

  return (
    <section className="mx-auto flex w-full max-w-5xl flex-col gap-8 pb-20">
      <PageHeader eyebrow="Моят профил" title={`Здравей, ${firstName}`}>
        Всичко за осиновяването ти на едно място: какво е следващата стъпка и какво се е променило.
      </PageHeader>

      {status === 'loading' && (
        <div aria-busy="true" aria-label="Зареждане" className="flex flex-col gap-3">
          {[0, 1, 2].map((i) => (
            <div key={i} className="h-24 animate-pulse rounded-[24px] bg-white/60" />
          ))}
        </div>
      )}

      {status === 'error' && (
        <StatePanel
          error
          title="Профилът не можа да се зареди."
          actions={[
            {
              label: 'Опитай пак',
              onClick: () => {
                setState({ status: 'loading', applications: [], walks: [], loadedAt: 0 })
                setRetry((n) => n + 1)
              },
            },
          ]}
        />
      )}

      {status === 'ready' && (
        <>
          <section aria-labelledby="next-title" className="flex flex-col gap-4">
            <h2 id="next-title" className="text-2xl font-bold text-deep">
              {hasOpenItems || feed.length === 0 ? 'Какво следва' : 'Последно по заявленията'}
            </h2>
            {feed.length > 0 ? (
              <ul className="flex flex-col gap-3">
                {feed.map((item) => (
                  <FeedItem key={item.key} item={item} />
                ))}
              </ul>
            ) : (
              <StatePanel
                title="Още нямаш заявления."
                text="Намери животно, което ти харесва, и подай заявление. Следващите стъпки ще се показват тук."
                actions={[{ label: 'Виж животните', to: '/animals' }]}
              />
            )}
          </section>

          <div className="grid gap-4 sm:grid-cols-2">
            <SummaryLink to="/applications/my" title="Моите заявления" text={applications.length > 0 ? `${plural(activeCount, 'активно', 'активни')} от ${applications.length}` : 'Още няма подадени'} />
            <SummaryLink to="/walks/my" title="Моите разходки" text={upcomingWalks > 0 ? plural(upcomingWalks, 'предстояща', 'предстоящи') : 'Няма предстоящи'} />
          </div>
        </>
      )}
    </section>
  )
}
