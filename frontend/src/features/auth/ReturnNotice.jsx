import { useEffect, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { fetchAnimalDetails } from '../animals/api'

const ACTIONS = {
  '/applications/new': 'да кандидатстваш за осиновяване',
  '/applications/my': 'да видиш заявленията си',
  '/walks/book': 'да запазиш разходка',
  '/walks/my': 'да видиш разходките си',
  '/account': 'да отвориш профила си',
}

export default function ReturnNotice({ lead }) {
  const from = useLocation().state?.from
  const animalId = from?.pathname === '/applications/new' ? new URLSearchParams(from.search).get('animalId') : null
  const [animalName, setAnimalName] = useState(null)

  useEffect(() => {
    if (!animalId) return undefined
    let active = true
    fetchAnimalDetails(animalId)
      .then((animal) => active && setAnimalName(animal.name))
      .catch(() => {})
    return () => {
      active = false
    }
  }, [animalId])

  if (!from) return null

  const action = ACTIONS[from.pathname] ?? 'да продължиш'
  const target = animalName ? ` на ${animalName}` : ''

  return (
    <p role="status" className="mb-3 rounded-2xl bg-mint/70 px-4 py-2 text-center font-sans text-sm font-bold text-deep">
      {lead}, за {action}
      {from.pathname === '/applications/new' ? target : ''}.
    </p>
  )
}
