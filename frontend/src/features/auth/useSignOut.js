import { useCallback } from 'react'
import { useToast } from '../../shared/toast/toastContext'
import { useAuth } from './AuthContext'

export default function useSignOut() {
  const { logout } = useAuth()
  const toast = useToast()
  return useCallback(async () => {
    await logout()
    toast.info('Изход от профила', 'До скоро!')
  }, [logout, toast])
}
