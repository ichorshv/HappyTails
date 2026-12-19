import { useEffect, useState } from 'react'
import { fetchMyApplications } from '../applications/api'
import { isFuture } from './format'

export default function useApplicantAlerts(user, refreshKey) {
  const [count, setCount] = useState(0)
  const applicant = user?.role === 'APPLICANT'

  useEffect(() => {
    if (!applicant) return undefined
    let active = true
    fetchMyApplications()
      .then((applications) => {
        if (!active) return
        const now = Date.now()
        const waiting = (Array.isArray(applications) ? applications : []).filter(
          (application) => application.status === 'YOUR_TURN' && (!application.deadline || isFuture(application.deadline, now)),
        )
        setCount(waiting.length)
      })
      .catch(() => active && setCount(0))
    return () => {
      active = false
    }
  }, [applicant, refreshKey])

  return applicant ? count : 0
}
