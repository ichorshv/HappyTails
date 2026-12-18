import apiClient from '../../shared/apiClient'

/**
 * One page of the public catalog (12 animals). `query` is the part of the address after "?",
 * e.g. "species=DOG&age=PUPPY&page=1"; without filters the server returns all animals.
 * Answer: { content, page, totalElements, totalPages }.
 */
export async function fetchCatalog(query) {
  const response = await apiClient.get('/animals', { params: new URLSearchParams(query) })
  return response.data
}

/** One animal with description, medical status, home requirements and photos. */
export async function fetchAnimalDetails(id) {
  const response = await apiClient.get(`/animals/${id}`)
  return response.data
}

// Admin panel (staff and admin)

/** One page of all animals, drafts included (12 per page); `status` '' means all. */
export async function fetchStaffAnimals(status, page) {
  const response = await apiClient.get('/admin/animals', {
    params: { status: status || undefined, page },
  })
  return response.data
}

/** All animals of a status in one list, for searching by name: the pages are loaded together. */
export async function fetchAllStaffAnimals(status) {
  const first = await fetchStaffAnimals(status, 0)
  const rest = await Promise.all(
    Array.from({ length: Math.max(first.totalPages - 1, 0) }, (_, index) =>
      fetchStaffAnimals(status, index + 1),
    ),
  )
  const content = [first, ...rest].flatMap((page) => page.content)
  return { content, totalElements: content.length, totalPages: 1 }
}

/** One animal for the edit form, also when it is a draft. */
export async function fetchStaffAnimal(id) {
  const response = await apiClient.get(`/admin/animals/${id}`)
  return response.data
}

/** New animal; it is always saved as a draft. */
export async function createAnimal(animal) {
  const response = await apiClient.post('/admin/animals', animal)
  return response.data
}

/** Replaces all fields of the animal; the status stays the same. */
export async function updateAnimal(id, animal) {
  const response = await apiClient.put(`/admin/animals/${id}`, animal)
  return response.data
}

/** Draft → available: the animal appears in the catalog. */
export async function publishAnimal(id) {
  const response = await apiClient.post(`/admin/animals/${id}/publish`)
  return response.data
}

/** Uploads one or more photos; either all are saved or none. */
export async function uploadPhotos(id, files) {
  const form = new FormData()
  for (const file of files) form.append('files', file)
  const response = await apiClient.post(`/admin/animals/${id}/photos`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return response.data
}

/** Deletes one photo by its address, e.g. "/api/animals/1/photos/15". */
export async function deletePhoto(id, photoUrl) {
  const photoId = photoUrl.split('/').pop()
  await apiClient.delete(`/admin/animals/${id}/photos/${photoId}`)
}

