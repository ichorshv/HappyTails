import AnimalDetailsPage from './AnimalDetailsPage'
import CatalogPage from './CatalogPage'

// Public pages: they go under <SiteLayout /> in app/router.jsx.
const animalRoutes = [
  { path: '/animals', element: <CatalogPage /> },
  { path: '/animals/:id', element: <AnimalDetailsPage /> },
]

export default animalRoutes