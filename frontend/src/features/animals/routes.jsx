import AnimalDetailsPage from './AnimalDetailsPage'
import CatalogPage from './CatalogPage'

// Public pages: they go under <SiteLayout /> in app/router.jsx.
const animalRoutes = [
  // smallGlows: SiteLayout shows smaller side glows in the background of the catalog
  { path: '/animals', element: <CatalogPage />, handle: { smallGlows: true } },
  { path: '/animals/:id', element: <AnimalDetailsPage /> },
]

export default animalRoutes