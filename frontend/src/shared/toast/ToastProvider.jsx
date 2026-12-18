import { useCallback, useEffect, useMemo, useState } from 'react'
import { ToastContext } from './toastContext'

const DURATION = { success: 3000, info: 3000, error: 3000 }
const LEAVE_MS = 180
const MAX_VISIBLE = 4

const TONES = {
  success: 'bg-teal text-white',
  info: 'bg-peach text-deep',
  error: 'bg-danger text-white',
}

const ICON_PATHS = {
  success: 'M20 6 9 17l-5-5',
  info: 'M12 8h.01M11 12h1v5h1',
  error: 'M12 7v6M12 17h.01',
}

function ToastItem({ toast, onClose }) {
  const [paused, setPaused] = useState(false)

  useEffect(() => {
    if (paused || toast.leaving) return undefined
    const timer = setTimeout(() => onClose(toast.id), DURATION[toast.type])
    return () => clearTimeout(timer)
  }, [paused, toast.leaving, toast.id, toast.type, onClose])

  return (
    <div
      role={toast.type === 'error' ? 'alert' : undefined}
      data-leaving={toast.leaving ? 'true' : undefined}
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      onFocus={() => setPaused(true)}
      onBlur={() => setPaused(false)}
      className="toast pointer-events-auto flex w-full max-w-sm items-start gap-3 rounded-[20px] border border-white/70 bg-white/90 py-3.5 pr-2 pl-4 font-sans shadow-[inset_0_1px_0_0_rgb(255_255_255/0.8),0_12px_36px_-10px_rgb(1_55_64/0.35)] backdrop-blur-xl"
    >
      <span
        aria-hidden="true"
        className={`mt-0.5 flex size-7 shrink-0 items-center justify-center rounded-full ${TONES[toast.type]}`}
      >
        <svg viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
          <path d={ICON_PATHS[toast.type]} />
        </svg>
      </span>
      <div className="min-w-0 flex-1">
        <p className="text-base leading-snug font-bold text-deep">{toast.title}</p>
        {toast.text && <p className="mt-0.5 text-sm text-deep/75">{toast.text}</p>}
      </div>
      <button
        type="button"
        aria-label="Затвори"
        onClick={() => onClose(toast.id)}
        className="flex size-8 shrink-0 cursor-pointer items-center justify-center rounded-full text-xl leading-none text-deep/50 transition hover:bg-mint/70 hover:text-deep"
      >
        ×
      </button>
    </div>
  )
}

/** Small messages for finished actions: they slide in at the bottom right and go away by themselves. */
export default function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const close = useCallback((id) => {
    setToasts((list) => list.map((toast) => (toast.id === id ? { ...toast, leaving: true } : toast)))
    setTimeout(() => setToasts((list) => list.filter((toast) => toast.id !== id)), LEAVE_MS)
  }, [])

  const api = useMemo(() => {
    const show = (type) => (title, text) => {
      const id = `${Date.now()}-${Math.random().toString(36).slice(2)}`
      setToasts((list) => [...list.filter((toast) => !toast.leaving).slice(-(MAX_VISIBLE - 1)), { id, type, title, text }])
    }
    return { success: show('success'), info: show('info'), error: show('error') }
  }, [])

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div
        aria-live="polite"
        className="pointer-events-none fixed inset-x-4 bottom-4 z-[100] flex flex-col items-end gap-3 sm:inset-x-auto sm:right-6 sm:bottom-6"
      >
        {toasts.map((toast) => (
          <ToastItem key={toast.id} toast={toast} onClose={close} />
        ))}
      </div>
    </ToastContext.Provider>
  )
}
