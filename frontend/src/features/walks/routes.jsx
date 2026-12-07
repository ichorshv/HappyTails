import ProtectedRoute from '../auth/ProtectedRoute'
import WalkCalendarPage from './WalkCalendarPage'
import MyWalksPage from './MyWalksPage'

const walkRoutes = [
    {
        element: <ProtectedRoute roles={['APPLICANT']} />,
        children: [
            { path: '/walks/book', element: <WalkCalendarPage /> },
            { path: '/walks/my', element: <MyWalksPage /> },
        ],
    },
]

export default walkRoutes