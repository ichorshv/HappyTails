
import ProtectedRoute from '../auth/ProtectedRoute'
import ApplicationFormPage from './ApplicationFormPage'
import MyApplicationsPage from './MyApplicationsPage'

const applicationRoutes = [
  {
    element: <ProtectedRoute roles={['APPLICANT']} />,
    children: [
      {
        path: '/applications/new',
        element: <ApplicationFormPage />,
      },
      {
        path: '/applications/my',
        element: <MyApplicationsPage />,
      },
    ],
  },
]

export default applicationRoutes
