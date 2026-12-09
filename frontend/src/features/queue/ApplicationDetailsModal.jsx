import { useEffect, useState } from 'react'
import apiClient, { toFormError } from '../../shared/apiClient'
import Modal from '../../shared/ui/Modal'
import FormError from '../auth/FormError'

const HOUSING = { APARTMENT: 'Апартамент', HOUSE: 'Къща' }

const DATE = new Intl.DateTimeFormat('bg-BG', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
})

const yesNo = (value) => (value ? 'Да' : 'Не')

/** One line of the questionnaire: what was asked and what the applicant answered. */
function Answer({ label, children }) {
  return (
    <div className="flex justify-between gap-4 border-t border-deep/10 py-2 first:border-t-0">
      <dt className="text-ink/70">{label}</dt>
      <dd className="text-right font-bold">{children}</dd>
    </div>
  )
}

/**
 * Window with one application for the staff: the applicant's motivation, the questionnaire answers
 * and the address (GET /api/admin/applications/{id}). It is shown only while a row is chosen, so
 * every opening starts loading from scratch.
 */
export default function ApplicationDetailsModal({ applicationId, onClose }) {
  const [details, setDetails] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let cancelled = false
    apiClient
      .get(`/admin/applications/${applicationId}`)
      .then((response) => {
        if (!cancelled) setDetails(response.data)
      })
      .catch((error) => {
        if (!cancelled) setError(toFormError(error).message)
      })
    return () => {
      cancelled = true
    }
  }, [applicationId])

  const answers = details?.answers

  return (
    <Modal open onClose={onClose} title={`Заявление №${applicationId}`} className="max-w-[560px]">
      {error && <FormError message={error} />}
      {!details && !error && <p className="text-ink/70">Зареждане…</p>}

      {details && (
        <>
          <p className="text-lg">
            <strong>{details.applicant.fullName ?? `Кандидат №${details.applicant.id}`}</strong>
            {' – '}
            {details.animal.name}
          </p>
          <p className="mt-1 text-sm text-ink/60">
            {[details.applicant.email, `подадено ${DATE.format(new Date(details.submittedAt))}`]
              .filter(Boolean)
              .join(' · ')}
          </p>

          {details.rejectionReason && (
            <p className="mt-3 font-bold text-danger">Причина за отказ: {details.rejectionReason}</p>
          )}

          <h3 className="mt-6 mb-2 font-bold">Мотивация</h3>
          <p className="rounded-2xl bg-mint/40 px-4 py-3 whitespace-pre-line">
            {answers?.motivation ?? 'Няма попълнен въпросник.'}
          </p>

          {answers && (
            <>
              <h3 className="mt-6 mb-2 font-bold">Условия на отглеждане</h3>
              <dl>
                <Answer label="Жилище">{HOUSING[answers.housingType] ?? answers.housingType}</Answer>
                <Answer label="Има двор">{yesNo(answers.hasYard)}</Answer>
                <Answer label="Деца под 6 години">{yesNo(answers.hasChildrenUnder6)}</Answer>
                <Answer label="Има котки">{yesNo(answers.hasCats)}</Answer>
                <Answer label="Има кучета">{yesNo(answers.hasDogs)}</Answer>
                <Answer label="Има опит">{yesNo(answers.hasExperience)}</Answer>
                <Answer label="Сам вкъщи">{answers.hoursAlonePerDay} ч. на ден</Answer>
              </dl>
            </>
          )}

          <h3 className="mt-6 mb-2 font-bold">Адрес</h3>
          <p>
            {details.address.street}, {details.address.city}, общ. {details.address.municipality}
          </p>
          {details.distanceKm != null && (
            <p className="mt-1 text-sm text-ink/60">
              {details.distanceKm.toFixed(1)} км от приюта
            </p>
          )}
        </>
      )}
    </Modal>
  )
}