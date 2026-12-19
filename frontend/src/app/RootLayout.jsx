import { Outlet, ScrollRestoration } from 'react-router-dom'
import ToastProvider from '../shared/toast/ToastProvider'
import PageTitle from './PageTitle'

export default function RootLayout() {
  return (
    <ToastProvider>
      <PageTitle />
      <ScrollRestoration />
      <Outlet />
    </ToastProvider>
  )
}
