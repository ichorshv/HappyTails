import { useEffect, useState } from 'react'
import AnimalCard from './AnimalCard'
import { fetchCatalog } from './api'

const COUNT = 4

export default function SimilarAnimals({ animal }) {
  const [result, setResult] = useState({ id: null, animals: [] })

  useEffect(() => {
    let active = true
    fetchCatalog(`species=${animal.species}`)
      .then((page) => {
        if (!active) return
        const others = page.content.filter((other) => other.id !== animal.id).slice(0, COUNT)
        setResult({ id: animal.id, animals: others })
      })
      .catch(() => active && setResult({ id: animal.id, animals: [] }))
    return () => {
      active = false
    }
  }, [animal.id, animal.species])

  const animals = result.id === animal.id ? result.animals : []
  if (animals.length === 0) return null

  return (
    <section aria-labelledby="similar-title">
      <h2 id="similar-title" className="text-2xl font-bold text-deep">
        {animal.species === 'DOG' ? 'Още кучета, които търсят дом' : 'Още котки, които търсят дом'}
      </h2>
      <ul className="mt-5 grid grid-cols-2 gap-3 sm:gap-4 lg:grid-cols-4">
        {animals.map((other) => (
          <li key={other.id}>
            <AnimalCard animal={other} />
          </li>
        ))}
      </ul>
    </section>
  )
}
