export const SPECIES = { DOG: 'Куче', CAT: 'Котка' }

export const SIZE = { SMALL: 'Малък', MEDIUM: 'Среден', LARGE: 'Голям' }

export const STATUS = {
  AVAILABLE: 'Свободен за осиновяване',
  RESERVED: 'Резервиран',
  ADOPTED: 'Осиновен',
}

export const REQUIREMENTS = {
  YARD: { label: 'Двор', icon: 'home' },
  NO_CATS: { label: 'Без котки', icon: 'ban' },
  NO_DOGS: { label: 'Без други кучета', icon: 'ban' },
  NO_SMALL_CHILDREN: { label: 'Без малки деца', icon: 'ban' },
  EXPERIENCE: { label: 'Опитен стопанин', icon: 'star' },
}

/** The filter buttons of the catalog; '' means "all". */
export const FILTERS = [
  {
    name: 'species',
    label: 'Вид',
    options: [
      { value: '', label: 'Всички' },
      { value: 'DOG', label: 'Кучета' },
      { value: 'CAT', label: 'Котки' },
    ],
  },
  {
    name: 'age',
    label: 'Възраст',
    options: [
      { value: '', label: 'Всички' },
      { value: 'PUPPY', label: 'До 1 г.' },
      { value: 'YOUNG', label: '1 – 3 г.' },
      { value: 'ADULT', label: 'Над 3 г.' },
    ],
  },
  {
    name: 'size',
    label: 'Размер',
    options: [
      { value: '', label: 'Всички' },
      { value: 'SMALL', label: 'Малък' },
      { value: 'MEDIUM', label: 'Среден' },
      { value: 'LARGE', label: 'Голям' },
    ],
  },
]

function plural(count, one, many) {
  return `${count} ${count === 1 ? one : many}`
}

/** 4 → "4 месеца", 25 → "2 години и 1 месец". */
export function formatAge(ageMonths) {
  const years = Math.floor(ageMonths / 12)
  const months = ageMonths % 12
  const yearsText = plural(years, 'година', 'години')
  const monthsText = plural(months, 'месец', 'месеца')
  if (years === 0) return monthsText
  if (months === 0) return yearsText
  return `${yearsText} и ${monthsText}`
}

export function yesNo(value) {
  return value ? 'Да' : 'Не'
}