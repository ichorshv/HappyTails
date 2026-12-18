import apiClient from '../../shared/apiClient'
import { fetchAnimalDetails } from '../animals/api'

/** Sends the application. Answer: { id, status } (status is SUBMITTED when the server answered 202). */
export async function submitApplication(payload) {
    const response = await apiClient.post('/applications', payload)
    return { ...response.data, accepted: response.status === 202 }
}

/**
 * The side panel needs one animal. It is loaded by its id, so it is found on any page of the
 * catalog. Answer: the animal (the panel reads `photoUrl`, the first photo), or null when the animal
 * does not exist or is not available for adoption.
 */
export async function fetchAnimal(id) {
    try {
        const animal = await fetchAnimalDetails(id)
        if (animal.status !== 'AVAILABLE') return null
        return { ...animal, photoUrl: animal.photos?.[0] ?? null }
    } catch (error) {
        if (error.response?.status === 404) return null
        throw error
    }
}

/** Returns the applications submitted by the logged-in applicant. */
export async function fetchMyApplications() {
    const response = await apiClient.get('/applications/my')
    return response.data
}

/** Withdraws an application belonging to the logged-in applicant. */
export async function withdrawApplication(applicationId) {
    const response = await apiClient.post(`/applications/${applicationId}/withdraw`)
    return response.data
}