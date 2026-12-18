import apiClient from '../../shared/apiClient'

export async function fetchMyWalks() {
  const response = await apiClient.get('/walks/my')
  return Array.isArray(response.data) ? response.data : []
}
