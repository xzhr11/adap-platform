import request from './request'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  me: () => request.get('/auth/me'),
  changePassword: (data) => request.put('/auth/password', data)
}

export const detectionApi = {
  upload: (formData) => request.post('/detection/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 90000,
    silent: true
  }),
  video: (formData) => request.post('/detection/video', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 180000,
    silent: true
  }),
  tasks: (params) => request.get('/detection/tasks', { params }),
  detail: (id) => request.get(`/detection/tasks/${id}`),
  health: () => request.get('/detection/health', { silent: true })
}

export const warningApi = {
  page: (params) => request.get('/warnings', { params }),
  detail: (id) => request.get(`/warnings/${id}`),
  handle: (id, remark) => request.post(`/warnings/${id}/handle`, { remark })
}

export const vehicleApi = {
  page: (params) => request.get('/vehicles', { params }),
  all: () => request.get('/vehicles/all'),
  create: (data) => request.post('/vehicles', data),
  update: (data) => request.put('/vehicles', data),
  remove: (id) => request.delete(`/vehicles/${id}`)
}

export const deviceApi = {
  page: (params) => request.get('/devices', { params }),
  create: (data) => request.post('/devices', data),
  update: (data) => request.put('/devices', data),
  remove: (id) => request.delete(`/devices/${id}`)
}

export const statApi = {
  dashboard: () => request.get('/stats/dashboard'),
  report: (days) => request.get('/stats/report', { params: { days } })
}

export const userApi = {
  page: (params) => request.get('/users', { params }),
  create: (data) => request.post('/users', data),
  updateStatus: (id, status) => request.put(`/users/${id}/status`, null, { params: { status } }),
  resetPassword: (id, password) => request.put(`/users/${id}/password`, { password })
}

export const aiApi = {
  suggest: (warningId) => request.post(`/ai/warnings/${warningId}/suggest`, null, { timeout: 60000 }),
  ask: (question) => request.post('/ai/ask', { question }, { timeout: 60000 }),
  recommend: () => request.get('/ai/recommend', { silent: true }),
  forecast: (days = 7) => request.get('/ai/forecast', { params: { days } })
}
