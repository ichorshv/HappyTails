const TIME_ZONE = 'Europe/Sofia'

const dayAndTime = new Intl.DateTimeFormat('bg-BG', {
  timeZone: TIME_ZONE,
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  hour: '2-digit',
  minute: '2-digit',
})

const dateAndTime = new Intl.DateTimeFormat('bg-BG', {
  timeZone: TIME_ZONE,
  day: 'numeric',
  month: 'long',
  hour: '2-digit',
  minute: '2-digit',
})

export function formatWalkStart(value) {
  return dayAndTime.format(new Date(value))
}

export function formatDeadline(value) {
  return dateAndTime.format(new Date(value))
}

export function isFuture(value, now) {
  const time = new Date(value).getTime()
  return Number.isFinite(time) && time > now
}
