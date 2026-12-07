import apiClient from '../../shared/apiClient'

/** Sends the application. Answer: { id, status } (status is SUBMITTED when the server answered 202). */
export async function submitApplication(payload) {
    const response = await apiClient.post('/applications', payload)
    return { ...response.data, accepted: response.status === 202 }
}

/**
 * The side panel needs one animal. The server has no GET /animals/{id} yet,
 * so for now we find it in the catalog. Replace this body when the detail endpoint exists.
 */
export async function fetchAnimal(id) {
    const response = await apiClient.get('/animals')
    return response.data.content.find((animal) => String(animal.id) === String(id)) ?? null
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
