import ProtectedRoute from '../auth/ProtectedRoute'
import AdminHome from './AdminHome'
import AdminLayout from './AdminLayout'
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
          {
            element: <ProtectedRoute roles={['ADMIN']} />,
            children: [{ path: 'users', element: <StaffPage /> }],
          },
        ],
      },
    ],
  },
]

export default adminRoutes
