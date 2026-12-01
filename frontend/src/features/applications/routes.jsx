import ProtectedRoute from '../auth/ProtectedRoute'
import ApplicationFormPage from './ApplicationFormPage'

// Only applicants can apply; everybody else sees "Нямате достъп".
const applicationRoutes = [
  {
    element: <ProtectedRoute roles={['APPLICANT']} />,
    children: [{ path: '/applications/new', element: <ApplicationFormPage /> }],
  },
]

export default applicationRoutes