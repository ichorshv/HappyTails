import { createBrowserRouter } from 'react-router-dom'
import accountRoutes from '../features/account/routes'
import adminRoutes from '../features/admin/routes'
import animalRoutes from '../features/animals/routes'
import applicationRoutes from '../features/applications/routes'
import authRoutes from '../features/auth/routes'
import walkRoutes from '../features/walks/routes'
import ErrorPage from './ErrorPage'
import HomePage from './HomePage'
import NotFoundPage from './NotFoundPage'
import RootLayout from './RootLayout'
import SiteLayout from './SiteLayout'

// Each feature exports its own routes; this file only collects them.
// Public pages go under <SiteLayout /> (navigation, layout grid container, footer).
// Pages for logged-in users go under <ProtectedRoute /> (features/auth/ProtectedRoute.jsx),
// e.g. { element: <ProtectedRoute roles={['STAFF', 'ADMIN']} />, children: adminRoutes }.
const router = createBrowserRouter([
  {
    element: <RootLayout />,
    errorElement: <ErrorPage />,
    children: [
      {
        // Public pages share the navigation and the footer
        element: <SiteLayout />,
        children: [
          { path: '/', element: <HomePage /> },
          ...animalRoutes,
          ...walkRoutes,
          ...accountRoutes,
          { path: '*', element: <NotFoundPage /> },
        ],
      },
      {
        // Applicant pages keep the site navigation and background
        element: <SiteLayout />,
        children: applicationRoutes,
      },
      ...authRoutes,

      ...adminRoutes,
    ],
  },
])

export default router
