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