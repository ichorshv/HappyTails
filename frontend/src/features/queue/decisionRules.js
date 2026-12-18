import apiClient from '../../shared/apiClient'

export const DECISIONS = {
  APPROVE: {
    title: 'Одобряване на кандидата',
    button: 'Одобри кандидата',
    text: 'Разходката е минала добре и кандидатът е подходящ. Животното става „Резервирано“, а останалите в опашката чакат, докато осиновяването приключи.',
    done: (name) => ({ title: 'Кандидатът е одобрен', text: `${name} може да вземе животното. Следва предаване.` }),
    send: (id) => apiClient.post(`/staff/applications/${id}/decision`, { decision: 'APPROVE' }),
  },
  REJECT: {
    title: 'Отказ',
    button: 'Откажи',
    text: 'Кандидатът ще види причината. Опашката продължава със следващия.',
    done: (name) => ({ title: 'Заявлението е отказано', text: `${name} ще види причината. Опашката продължава.` }),
    send: (id, reason) =>
      apiClient.post(`/staff/applications/${id}/decision`, { decision: 'REJECT', reason }),
  },
  COMPLETE: {
    title: 'Предаване на животното',
    button: 'Потвърди предаването',
    text: 'Потвърдете, когато животното е предадено на кандидата. Заявлението се приключва, а животното става „Осиновено“.',
    done: (name) => ({ title: 'Животното е предадено', text: `Осиновяването от ${name} е приключено.` }),
    send: (id) => apiClient.post(`/staff/applications/${id}/complete`),
  },
}

export const PRIMARY_ACTIONS = ['APPROVE', 'COMPLETE']

export function applicantLabel(row) {
  return row.applicantName ?? `Кандидат №${row.applicantId}`
}

