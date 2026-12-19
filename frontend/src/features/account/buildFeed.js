import { formatDeadline, formatWalkStart, isFuture } from './format'

const ACTION = 'action'
const INFO = 'info'
const DONE = 'done'

const CLOSED_TEXT = {
  APPROVED: (name) => ({ title: `Заявлението за ${name} е одобрено`, text: 'Заявлението ти е одобрено от приюта.' }),
  COMPLETED: (name) => ({ title: `Осиновяването на ${name} е завършено`, text: 'Процесът по осиновяване е завършен.' }),
  REJECTED: (name) => ({ title: `Заявлението за ${name} не е одобрено`, text: 'Можеш да разгледаш другите животни, които чакат дом.' }),
  EXPIRED: (name) => ({ title: `Срокът за ${name} изтече`, text: 'Срокът за действие на заявлението е изтекъл.' }),
}

const MAX_DONE = 3

const ORDER = { [ACTION]: 0, [INFO]: 1, [DONE]: 2 }

export default function buildFeed(applications, walks, now) {
  const items = []

  for (const application of applications) {
    const name = application.animalName ?? 'животното'
    const key = `application-${application.id}`

    if (application.status === 'YOUR_TURN') {
      const open = !application.deadline || isFuture(application.deadline, now)
      items.push(
        open
          ? {
              key,
              tone: ACTION,
              title: `Дойде твоят ред за ${name}`,
              text: application.deadline
                ? `Запази час за опознавателна среща до ${formatDeadline(application.deadline)}.`
                : 'Запази час за опознавателна среща.',
              to: `/walks/book?animalId=${application.animalId}&applicationId=${application.id}`,
              label: 'Запази час',
            }
          : { key, tone: INFO, title: `Срокът за ${name} изтече`, text: 'Заявлението скоро ще бъде затворено.', to: '/applications/my', label: 'Заявления' },
      )
    } else if (application.status === 'WAITING') {
      items.push({
        key,
        tone: INFO,
        title: `Чакаш за ${name}`,
        text: application.queuePosition > 0 ? `Позиция № ${application.queuePosition} в опашката.` : 'Има други кандидати преди теб.',
        to: '/applications/my',
        label: 'Заявления',
      })
    } else if (application.status === 'SUBMITTED') {
      items.push({
        key,
        tone: INFO,
        title: `Заявлението за ${name} се разглежда`,
        text: 'Екипът на приюта ще го прегледа скоро.',
        to: '/applications/my',
        label: 'Заявления',
      })
    } else if (CLOSED_TEXT[application.status]) {
      items.push({ key, tone: DONE, ...CLOSED_TEXT[application.status](name), to: '/applications/my', label: 'Заявления' })
    }
  }

  for (const walk of walks) {
    if (!isFuture(walk.startsAt, now)) continue
    items.push({
      key: `walk-${walk.id}`,
      tone: ACTION,
      title: `Разходка с ${walk.animal?.name ?? 'животното'}`,
      text: formatWalkStart(walk.startsAt),
      to: '/walks/my',
      label: 'Виж или откажи',
      sortTime: new Date(walk.startsAt).getTime(),
    })
  }

  const sorted = items
    .map((item, index) => ({ ...item, index }))
    .sort((a, b) => ORDER[a.tone] - ORDER[b.tone] || (a.sortTime ?? 0) - (b.sortTime ?? 0) || a.index - b.index)
  let done = 0
  return sorted.filter((item) => item.tone !== DONE || ++done <= MAX_DONE)
}
