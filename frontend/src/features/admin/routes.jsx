import ProtectedRoute from '../auth/ProtectedRoute'
import AdminHome from './AdminHome'
import AdminLayout from './AdminLayout'
import StaffQueuePage from '../queue/StaffQueuePage'
import StaffWalksPage from '../walks/StaffWalksPage'
import SettingsPage from './SettingsPage'
import StaffPage from './StaffPage'

// /admin is for staff and admin; screens for the admin only get their own ProtectedRoute.
const adminRoutes = [
  {
    path: '/admin',
    element: <ProtectedRoute roles={['STAFF', 'ADMIN']} />,
    children: [
      {
        element: <AdminLayout />,
        children: [
          { index: true, element: <AdminHome /> },
          { path: 'applications', element: <StaffQueuePage /> },
          { path: 'walks', element: <StaffWalksPage /> },
          {
            element: <ProtectedRoute roles={['ADMIN']} />,
            children: [
              { path: 'users', element: <StaffPage /> },
              { path: 'settings', element: <SettingsPage /> },
            ],
          },
        ],
      },
    ],
  },
]

export default adminRoutes