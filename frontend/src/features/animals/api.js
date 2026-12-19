import apiClient from '../../shared/apiClient'

export async function fetchCatalog(query) {
  const response = await apiClient.get('/animals', { params: new URLSearchParams(query) })
  return response.data
}

export async function fetchAnimalDetails(id) {
  const response = await apiClient.get(`/animals/${id}`)
  return response.data
}

export async function fetchStaffAnimals(status, page) {
  const response = await apiClient.get('/admin/animals', {
    params: { status: status || undefined, page },
  })
  return response.data
}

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

export async function fetchStaffAnimal(id) {
  const response = await apiClient.get(`/admin/animals/${id}`)
  return response.data
}

export async function createAnimal(animal) {
  const response = await apiClient.post('/admin/animals', animal)
  return response.data
}

export async function updateAnimal(id, animal) {
  const response = await apiClient.put(`/admin/animals/${id}`, animal)
  return response.data
}

export async function deleteAnimal(id) {
  await apiClient.delete(`/admin/animals/${id}`)
}

export async function unpublishAnimal(id) {
  const response = await apiClient.post(`/admin/animals/${id}/unpublish`)
  return response.data
}

export async function publishAnimal(id) {
  const response = await apiClient.post(`/admin/animals/${id}/publish`)
  return response.data
}

export async function uploadPhotos(id, files) {
  const form = new FormData()
  for (const file of files) form.append('files', file)
  const response = await apiClient.post(`/admin/animals/${id}/photos`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return response.data
}

export async function deletePhoto(id, photoUrl) {
  const photoId = photoUrl.split('/').pop()
  await apiClient.delete(`/admin/animals/${id}/photos/${photoId}`)
}
