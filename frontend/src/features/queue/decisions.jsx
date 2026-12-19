import { useState } from 'react'
import { toFormError } from '../../shared/apiClient'
import Modal from '../../shared/ui/Modal'
import FormError from '../auth/FormError'
import { SMALL_BUTTON } from '../admin/styles'
import { DECISIONS, PRIMARY_ACTIONS, applicantLabel } from './decisionRules'

const REASON_MAX = 500

export function DecisionButtons({ row, onAction }) {
  const actions = [...row.actions].sort(
    (a, b) => PRIMARY_ACTIONS.includes(a) - PRIMARY_ACTIONS.includes(b),
  )
  return actions.map((action) => (
    <button
      key={action}
      type="button"
      onClick={() => onAction(row, action)}
      className={`${SMALL_BUTTON} ${
        action === 'REJECT'
          ? 'text-danger'
          : 'border-transparent bg-linear-to-r from-leaf to-teal text-white hover:opacity-90'
      }`}
    >
      {DECISIONS[action].button}
    </button>
  ))
}

/** Asks to confirm one decision, sends it and tells the screen the result through `onDone({ title, text, type })`. */
export default function DecisionDialog({ pending, animalName, onClose, onDone }) {
  const { row, action } = pending
  const [reason, setReason] = useState('')
  const [reasonError, setReasonError] = useState(null)
  const [sending, setSending] = useState(false)
  const [decisionError, setDecisionError] = useState(null)
  const decision = DECISIONS[action]

  async function confirm() {
    const trimmed = reason.trim()
    if (action === 'REJECT' && !trimmed) {
      setReasonError('Напишете причина за отказа.')
      return
    }
    setSending(true)
    setDecisionError(null)
    try {
      await decision.send(row.id, trimmed)
      onDone(decision.done(applicantLabel(row)))
    } catch (error) {
      if (error?.response?.data?.code === 'APPLICATION_INVALID_STATUS_TRANSITION') {
        onDone({ type: 'info', title: 'Заявлението вече е с друг статус', text: 'Данните са обновени.' })
      } else {
        setDecisionError(toFormError(error).message)
        setSending(false)
      }
    }
  }

  return (
    <Modal open onClose={() => !sending && onClose()} title={decision.title} className="max-w-[30rem]">
      <p>
        <strong>{applicantLabel(row)}</strong>
        {animalName && ` – ${animalName}`}
      </p>
      <p className="mt-2 text-ink/70">{decision.text}</p>

      {action === 'REJECT' && (
        <div className="mt-5">
          <label htmlFor="reject-reason" className="mb-1 block px-1 text-sm font-bold">
            Причина
          </label>
          <textarea
            id="reject-reason"
            rows={3}
            maxLength={REASON_MAX}
            value={reason}
            onChange={(event) => {
              setReason(event.target.value)
              setReasonError(null)
            }}
            aria-invalid={reasonError ? true : undefined}
            aria-describedby={reasonError ? 'reject-reason-error' : undefined}
            className={`w-full rounded-2xl bg-mint/40 px-4 py-3 text-ink outline-none focus-visible:ring-2 focus-visible:ring-ink ${
              reasonError ? 'ring-2 ring-danger' : ''
            }`}
          />
          <p className="flex justify-between px-1 text-sm">
            <span id="reject-reason-error" className="font-bold text-danger">
              {reasonError}
            </span>
            <span className="text-ink/50">
              {reason.length}/{REASON_MAX}
            </span>
          </p>
        </div>
      )}

      {decisionError && (
        <div className="mt-4">
          <FormError message={decisionError} />
        </div>
      )}

      <div className="mt-6 flex flex-wrap items-center gap-4">
        <button
          type="button"
          disabled={sending}
          onClick={confirm}
          className={`inline-flex h-11 cursor-pointer items-center rounded-pill px-7 font-bold text-white shadow-soft transition disabled:cursor-wait disabled:opacity-60 ${
            action === 'REJECT' ? 'bg-danger hover:bg-danger/90' : 'bg-linear-to-r from-leaf to-teal hover:opacity-90'
          }`}
        >
          {sending ? 'Изпращане…' : decision.button}
        </button>
        <button
          type="button"
          disabled={sending}
          onClick={onClose}
          className="cursor-pointer font-bold underline"
        >
          Назад
        </button>
      </div>
    </Modal>
  )
}
