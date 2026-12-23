import { request } from './client'

// application-service (le microservice d'Ines)
export const applicationsApi = {
  submit: (payload) => request('/api/applications', { method: 'POST', body: payload }),
  mine: () => request('/api/applications/me'),
  get: (id) => request(`/api/applications/${id}`),
  history: (id) => request(`/api/applications/${id}/history`),
  byOffer: (offerId) => request(`/api/applications/offer/${offerId}`),
  updateStatus: (id, statut) => request(`/api/applications/${id}/status`, { method: 'PATCH', body: { statut } }),
  withdraw: (id, raison) => request(`/api/applications/${id}`, { method: 'DELETE', body: { raison } }),
  notes: (id) => request(`/api/applications/${id}/notes`),
  addNote: (id, contenu) => request(`/api/applications/${id}/notes`, { method: 'POST', body: { contenu } }),
}

// Lecture seule des services des camarades (contrats de la branche main)
export const offersApi = {
  list: () => request('/api/offers'),
  get: (id) => request(`/api/offers/${id}`),
  byCompany: (companyId) => request(`/api/offers/company/${companyId}`),
}

export const cvsApi = {
  byStudent: (studentId) => request(`/api/cvs/student/${encodeURIComponent(studentId)}`),
  get: (id) => request(`/api/cvs/${id}`),
}

// interview-service (le microservice de Feriel) : entretiens + feedback
export const interviewsApi = {
  all: () => request('/api/interviews'),
  byStudent: (studentId) => request(`/api/interviews/student/${encodeURIComponent(studentId)}`),
  byApplication: (applicationId) => request(`/api/interviews/application/${applicationId}`),
  create: (payload) => request('/api/interviews', { method: 'POST', body: payload }),
  changeStatus: (id, statut) => request(`/api/interviews/${id}/status`, { method: 'PATCH', body: { statut } }),
  remove: (id) => request(`/api/interviews/${id}`, { method: 'DELETE' }),
  feedback: (id) => request(`/api/interviews/${id}/feedback`),
  addFeedback: (id, payload) => request(`/api/interviews/${id}/feedback`, { method: 'POST', body: payload }),
}
