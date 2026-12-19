import { useState } from 'react'
import { useToast } from '../../shared/toast/toastContext'
import { Link, useOutletContext } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import ApplicationDetailsModal from '../queue/ApplicationDetailsModal'
import { applicantLabel } from '../queue/decisionRules'
import DecisionDialog, { DecisionButtons } from '../queue/decisions'
import { GLASS, SMALL_BUTTON, initials } from './styles'

const TASK_TEXT = {
  WALK_SCHEDULED: 'След разходката: одобрете или откажете кандидата.',
  APPROVED: 'Одобрен. Потвърдете предаването, когато животното бъде предадено.',
}

function queueLink(task) {
  return task ? `/admin/applications?animal=${task.animalId}` : '/admin/applications'
}

function StatCard({ to, value, label, hint, urgent }) {
  return (
    <Link
      to={to}
      className={`group relative flex flex-col gap-1 rounded-3xl p-5 transition hover:-translate-y-px hover:bg-white/70 ${GLASS}`}
    >
      <span
        aria-hidden="true"
        className="absolute top-5 right-5 text-lg font-bold text-deep/30 transition group-hover:translate-x-0.5 group-hover:text-deep"
      >
        →
      </span>
      <span
        className={`font-display text-4xl font-bold ${value > 0 ? 'text-deep' : 'text-deep/35'}`}
      >
        {value}
        {urgent && value > 0 && (
          <span aria-hidden="true" className="mb-4 ml-2 inline-block size-2.5 rounded-full bg-coral" />
        )}
      </span>
      <span className="font-bold">{label}</span>
      <span className="text-sm text-ink/60">{hint}</span>
    </Link>
  )
}

function Panel({ title, children }) {
  return (
    <section className={`overflow-hidden rounded-3xl ${GLASS}`}>
      <h2 className="border-b border-white/70 px-5 py-4 font-display text-xl font-bold">{title}</h2>
      {children}
    </section>
  )
}

function Empty({ children }) {
  return <p className="px-5 py-8 text-center text-ink/70">{children}</p>
}

/** /admin: what waits for the staff today, with a link to each place that needs action. */
export default function AdminHome() {
  const { user } = useAuth()
  const summary = useOutletContext()
  const firstName = user.fullName.split(' ')[0]
  const [pending, setPending] = useState(null)
  const [viewingId, setViewingId] = useState(null)
  const toast = useToast()

  function handleDone({ type = 'success', title, text }) {
    setPending(null)
    toast[type](title, text)
    summary.reload()
  }

  if (summary.status === 'error') {
    return (
      <section className="font-sans">
        <h1 className="font-display text-3xl font-bold sm:text-4xl">Здравей, {firstName}!</h1>
        <div className={`mt-6 rounded-3xl px-5 py-12 text-center ${GLASS}`}>
          <p className="font-bold">Не успяхме да заредим прегледа.</p>
          <button type="button" onClick={summary.reload} className={`${SMALL_BUTTON} mt-3`}>
            Опитай пак
          </button>
        </div>
      </section>
    )
  }

  if (summary.status === 'loading') {
    return (
      <section aria-busy="true" className="font-sans">
        <h1 className="font-display text-3xl font-bold sm:text-4xl">Здравей, {firstName}!</h1>
        <div className="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[0, 1, 2, 3].map((index) => (
            <div key={index} className="h-32 animate-pulse rounded-3xl bg-white/50" />
          ))}
        </div>
      </section>
    )
  }

  const tasks = [...summary.toApprove, ...summary.toComplete]
  const walkByApplication = new Map(summary.walks.map((walk) => [walk.applicationId, walk]))
  const nextWalks = summary.upcomingWalks.slice(0, 5)

  return (
    <section className="font-sans">
      <h1 className="font-display text-3xl font-bold sm:text-4xl">Здравей, {firstName}!</h1>
      <p className="mt-1 text-ink/70">
        {summary.needsAction > 0
          ? `${summary.needsAction} ${summary.needsAction === 1 ? 'заявление чака' : 'заявления чакат'} решение.`
          : 'Нищо не чака решение в момента.'}
      </p>


      <div className="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          to={queueLink(summary.toApprove[0])}
          value={summary.toApprove.length}
          label="След разходка"
          hint="Одобрете или откажете"
          urgent
        />
        <StatCard
          to={queueLink(summary.toComplete[0])}
          value={summary.toComplete.length}
          label="За предаване"
          hint="Одобрени, чакат предаване"
          urgent
        />
        <StatCard
          to="/admin/walks"
          value={summary.walksToday}
          label="Разходки днес"
          hint={`${summary.upcomingWalks.length} през следващите 7 дни`}
        />
        <StatCard
          to="/admin/animals?status=DRAFT"
          value={summary.drafts}
          label="Чернови"
          hint="Не са публикувани в каталога"
        />
      </div>

      <div className="mt-6 grid items-start gap-6 xl:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
        <Panel title="Какво чака действие">
          {tasks.length === 0 ? (
            <Empty>Всичко е наред. Нови задачи се появяват тук, когато има разходка или одобрено заявление.</Empty>
          ) : (
            <ul>
              {tasks.map((task) => {
                const walk = walkByApplication.get(task.id)
                const name = applicantLabel(task)
                return (
                  <li
                    key={task.id}
                    className="flex flex-wrap items-center gap-x-4 gap-y-3 border-t border-white/70 px-5 py-4 first:border-t-0"
                  >
                    <span
                      aria-hidden="true"
                      className="flex size-9 shrink-0 items-center justify-center rounded-full bg-deep/10 text-sm font-bold"
                    >
                      {initials(name)}
                    </span>
                    <div className="min-w-0 flex-1 basis-48">
                      <p className="truncate font-bold">
                        {name} ·{' '}
                        <Link to={queueLink(task)} className="hover:underline">
                          {task.animalName}
                        </Link>
                      </p>
                      <p className="text-sm text-ink/60">
                        {TASK_TEXT[task.status]}
                        {walk && task.status === 'WALK_SCHEDULED' && ` Разходка: ${walk.relativeDay ?? walk.dayText}, ${walk.timeText}.`}
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      <button type="button" onClick={() => setViewingId(task.id)} className={SMALL_BUTTON}>
                        Виж данните
                      </button>
                      <DecisionButtons row={task} onAction={(row, action) => setPending({ row, action })} />
                    </div>
                  </li>
                )
              })}
            </ul>
          )}
        </Panel>

        <Panel title="Следващи разходки">
          {nextWalks.length === 0 ? (
            <Empty>Няма предстоящи разходки.</Empty>
          ) : (
            <ul>
              {nextWalks.map((walk) => (
                <li key={walk.id} className="border-t border-white/70 first:border-t-0">
                  <Link
                    to={`/admin/walks?date=${walk.dateKey}`}
                    className="flex items-center gap-4 px-5 py-3 transition hover:bg-white/40"
                  >
                    <span className="w-32 shrink-0 text-sm">
                      <span className="block font-bold capitalize">{walk.relativeDay ?? walk.dayText}</span>
                      <span className="block text-ink/60">{walk.timeText}</span>
                    </span>
                    <span className="min-w-0">
                      <span className="block truncate font-bold">{walk.animal?.name}</span>
                      <span className="block truncate text-sm text-ink/60">{walk.applicant?.fullName}</span>
                    </span>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </Panel>
      </div>

      {pending && (
        <DecisionDialog
          key={`${pending.row.id}-${pending.action}`}
          pending={pending}
          animalName={pending.row.animalName}
          onClose={() => setPending(null)}
          onDone={handleDone}
        />
      )}

      {viewingId !== null && (
        <ApplicationDetailsModal applicationId={viewingId} onClose={() => setViewingId(null)} />
      )}
    </section>
  )
}
