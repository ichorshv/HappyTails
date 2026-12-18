import ProtectedRoute from '../auth/ProtectedRoute'
import AccountPage from './AccountPage'

const accountRoutes = [
  {
    element: <ProtectedRoute roles={['APPLICANT']} />,
    children: [{ path: '/account', element: <AccountPage /> }],
  },
]

export default accountRoutes
