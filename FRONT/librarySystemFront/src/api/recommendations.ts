import http from './index'

export async function listRecommendations() {
  return http.get('/recommendations') as any
}
export async function listAdminRecommendations() {
  return http.get('/recommendations/admin') as any
}
export async function createRecommendation(data: any) {
  return http.post('/recommendations', data) as any
}
export async function updateRecommendation(id: number, data: any) {
  return http.put(`/recommendations/${id}`, data) as any
}
export async function deleteRecommendation(id: number) {
  return http.delete(`/recommendations/${id}`) as any
}
