import { useCallback, useEffect, useState } from 'react'
import apiClient from '../../shared/apiClient'

const TIME_ZONE = 'Europe/Sofia'
const DAY_MS = 24 * 60 * 60 * 1000

const dayKey = new Intl.DateTimeFormat('en-CA', { timeZone: TIME_ZONE })
const dayLabel = new Intl.DateTimeFormat('bg-BG', {
  timeZone: TIME_ZONE,
  weekday: 'short',
  day: 'numeric',
  month: 'short',
})
const timeLabel = new Intl.DateTimeFormat('bg-BG', {
  timeZone: TIME_ZONE,
  hour: '2-digit',
  minute: '2-digit',
})

const WAITING = ['SUBMITTED', 'WAITING', 'YOUR_TURN']

function describeWalk(walk, now) {
  const todayKey = dayKey.format(new Date(now))
  const tomorrowKey = dayKey.format(new Date(now + DAY_MS))
  const start = new Date(walk.startsAt)
  const key = dayKey.format(start)
  const end = walk.endsAt ? new Date(walk.endsAt) : null
  return {
    ...walk,
    dateKey: key,
    today: key === todayKey,
    past: (end ?? start).getTime() < now,
    relativeDay: key === todayKey ? 'Днес' : key === tomorrowKey ? 'Утре' : null,
    dayText: dayLabel.format(start),
    timeText: `${timeLabel.format(start)}${end ? ` – ${timeLabel.format(end)}` : ''}`,
  }
}

const WALK_DAYS = 7

const isoDay = new Intl.DateTimeFormat('sv-SE', { timeZone: TIME_ZONE })

function nextDays(now) {
  const start = new Date(`${isoDay.format(new Date(now))}T12:00:00Z`)
  return Array.from({ length: WALK_DAYS }, (_, index) => {
    const day = new Date(start)
    day.setUTCDate(day.getUTCDate() + index)
    return day.toISOString().slice(0, 10)
  })
}

async function loadWalks(now) {
  const responses = await Promise.all(
    nextDays(now).map((date) => apiClient.get('/admin/walks', { params: { date } })),
  )
  return responses
    .flatMap((response) => (Array.isArray(response.data) ? response.data : []))
    .sort((a, b) => new Date(a.startsAt) - new Date(b.startsAt))
}

async function load() {
  const [animalsResponse, walkList, draftsResponse] = await Promise.all([
    apiClient.get('/staff/applications/animals'),
    loadWalks(Date.now()),
    apiClient.get('/admin/animals', { params: { status: 'DRAFT', page: 0 } }),
  ])
  const animals = animalsResponse.data
  const queues = await Promise.all(
    animals.map((animal) =>
      apiClient
        .get('/staff/applications', { params: { animalId: animal.animalId } })
        .then((response) => response.data),
    ),
  )
  const now = Date.now()
  const items = animals.flatMap((animal, index) =>
    queues[index]
      .filter((row) => row.position != null)
      .map((row) => ({ ...row, animalId: animal.animalId, animalName: animal.name })),
  )
  const walks = walkList.map((walk) => describeWalk(walk, now))
  const toApprove = items.filter((item) => item.status === 'WALK_SCHEDULED')
  const toComplete = items.filter((item) => item.status === 'APPROVED')
  const byAnimal = {}
  for (const item of [...toApprove, ...toComplete]) {
    byAnimal[item.animalId] = (byAnimal[item.animalId] ?? 0) + 1
  }
  return {
    toApprove,
    toComplete,
    needsAction: toApprove.length + toComplete.length,
    waiting: items.filter((item) => WAITING.includes(item.status)).length,
    byAnimal,
    walks,
    walksToday: walks.filter((walk) => walk.today && !walk.past).length,
    upcomingWalks: walks.filter((walk) => !walk.past),
    drafts: draftsResponse.data.totalElements ?? 0,
  }
}

/** What waits for the staff: applications to decide, walks today, drafts. Reloads when `refreshKey` changes. */
export default function useAdminSummary(refreshKey) {
  const [state, setState] = useState({ status: 'loading' })
  const [bump, setBump] = useState(0)

  useEffect(() => {
    let current = true
    load()
      .then((data) => current && setState({ status: 'ready', ...data }))
      .catch(() => current && setState((previous) => (previous.status === 'ready' ? previous : { status: 'error' })))
    return () => {
      current = false
    }
  }, [refreshKey, bump])

  const reload = useCallback(() => setBump((value) => value + 1), [])
  return { ...state, reload }
}
