import { useEffect } from 'react'
import { matchPath, useLocation } from 'react-router-dom'
import { formatTitle } from '../shared/usePageTitle'

const TITLES = [
  ['/', null],
  ['/animals', 'Животни'],
  ['/login', 'Вход'],
  ['/register', 'Регистрация'],
  ['/applications/new', 'Заявление за осиновяване'],
  ['/applications/my', 'Моите заявления'],
  ['/walks/book', 'Запази разходка'],
  ['/walks/my', 'Моите разходки'],
  ['/account', 'Моят профил'],
  ['/admin', 'Админ панел'],
  ['/admin/animals', 'Животни · Админ панел'],
  ['/admin/animals/new', 'Ново животно · Админ панел'],
  ['/admin/animals/:id', 'Животно · Админ панел'],
  ['/admin/applications', 'Заявления · Админ панел'],
  ['/admin/walks', 'Разходки · Админ панел'],
  ['/admin/map', 'Карта · Админ панел'],
  ['/admin/users', 'Служители · Админ панел'],
  ['/admin/settings', 'Настройки · Админ панел'],
]

export default function PageTitle() {
  const { pathname } = useLocation()

  useEffect(() => {
    if (pathname.startsWith('/animals/')) return
    const found = TITLES.find(([pattern]) => matchPath({ path: pattern, end: true }, pathname))
    document.title = formatTitle(found ? found[1] : 'Страницата не е намерена')
  }, [pathname])

  return null
}
