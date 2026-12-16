import { onlyErrors, validatePlace } from '../auth/validation'

export const MOTIVATION_MIN = 10
export const MOTIVATION_MAX = 500

/** Step 1: only the address (name and email come from the account). */
export function validatePersonal({ street, city, municipality }) {
    return onlyErrors({
        city: validatePlace(city, 'Въведете град.'),
        municipality: validatePlace(municipality, 'Въведете община.'),
        street: validatePlace(street, 'Въведете улица и номер.'),
    })
}

/** Step 2: how many hours the animal stays alone must be chosen. */
export function validateHome({ hoursAlonePerDay }) {
    return onlyErrors({
       hoursAlonePerDay: hoursAlonePerDay === null ? 'Изберете колко часа дневно животното ще е само.' : null, 
    })
}

/** Step 3: experience answer, motivation and consent. */
export function validateExperience({ hasExperience, motivation, consent }) {
    const length = motivation.trim().length
    let motivationError = null
    if (length === 0) motivationError = 'Разкажете ни защо искате да осиновите.'
    else if (length < MOTIVATION_MIN) motivationError = `Напишете поне ${MOTIVATION_MIN} знака.`
    else if (length > MOTIVATION_MAX) motivationError = `Най-много ${MOTIVATION_MAX} знака.`
    return onlyErrors({
        hasExperience: hasExperience === null ? 'Изберете отговор.' : null,
        motivation: motivationError,
        consent: consent ? null : 'Трябва да се съгласите с обработката на данните.',
    })
}

/** Builds the body of POST /api/applications (the contract is in docs/api/applications.md). */
export function buildPayload(animalId, form) {
    return {
        animalId: Number(animalId),
        answers: {
            housingType: form.housingType,
            hasYard: form.hasYard,
            hasChildrenUnder6: form.hasChildrenUnder6,
            hasCats: form.hasCats,
            hasDogs: form.hasDogs,
            hasExperience: form.hasExperience,
            hoursAlonePerDay: form.hoursAlonePerDay,
            motivation: form.motivation.trim(),
        },
        address: {
            street: form.street.trim(),
            city: form.city.trim(),
            municipality: form.municipality.trim(),
        },
    }
}