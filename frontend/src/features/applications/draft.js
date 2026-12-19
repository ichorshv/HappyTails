const PREFIX = 'happytails.application-draft'
const MAX_AGE_MS = 14 * 24 * 60 * 60 * 1000

function storageKey(userId, animalId) {
  return `${PREFIX}.${userId}.${animalId}`
}

export function loadDraft(userId, animalId) {
  try {
    const saved = JSON.parse(localStorage.getItem(storageKey(userId, animalId)))
    if (!saved || Date.now() - saved.savedAt > MAX_AGE_MS) return null
    return { form: saved.form, step: saved.step }
  } catch {
    return null
  }
}

export function saveDraft(userId, animalId, form, step) {
  try {
    localStorage.setItem(storageKey(userId, animalId), JSON.stringify({ form: { ...form, consent: false }, step, savedAt: Date.now() }))
  } catch {
    return
  }
}

export function clearDraft(userId, animalId) {
  try {
    localStorage.removeItem(storageKey(userId, animalId))
  } catch {
    return
  }
}
