import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

// Bearer token held strictly in memory (never written to localStorage/sessionStorage).
let authToken = null;
export const setAuthToken = (token) => {
  authToken = token;
};
export const getAuthToken = () => authToken;

const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  if (authToken) {
    config.headers.Authorization = `Bearer ${authToken}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const message =
      error.response?.data?.message ||
      (error.code === 'ECONNABORTED' ? 'Request timed out. Please try again.' : null) ||
      (!error.response ? 'Unable to reach AgriSync server at ' + API_BASE_URL : 'Request failed.');
    const enriched = new Error(message);
    enriched.status = error.response?.status;
    enriched.fieldErrors = error.response?.data?.fieldErrors || null;
    return Promise.reject(enriched);
  }
);

export const authApi = {
  register: (payload) => api.post('/auth/register', payload).then((r) => r.data),
  login: (payload) => api.post('/auth/login', payload).then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
  updateProfile: (payload) => api.put('/auth/profile', payload).then((r) => r.data),
};

export const locationApi = {
  districts: () => api.get('/locations/districts').then((r) => r.data),
  mandals: (districtId) => api.get(`/locations/districts/${districtId}/mandals`).then((r) => r.data),
  villages: (mandalId) => api.get(`/locations/mandals/${mandalId}/villages`).then((r) => r.data),
  importCsv: (file) => {
    const fd = new FormData();
    fd.append('file', file);
    return api.post('/admin/locations/import', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data);
  },
};

export const referenceApi = {
  categories: () => api.get('/categories').then((r) => r.data),
  activities: () => api.get('/activities').then((r) => r.data),
};

export const machineryApi = {
  search: (params) => api.get('/machinery', { params }).then((r) => r.data),
  nearby: (params) => api.get('/machinery/nearby', { params }).then((r) => r.data),
  mine: () => api.get('/machinery/mine').then((r) => r.data),
  byId: (id) => api.get(`/machinery/${id}`).then((r) => r.data),
  create: (payload) => api.post('/machinery', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/machinery/${id}`, payload).then((r) => r.data),
  deactivate: (id) => api.delete(`/machinery/${id}`),
  uploadImage: (file) => {
    const fd = new FormData();
    fd.append('file', file);
    return api.post('/machinery/upload-image', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data);
  },
  availability: (id) => api.get(`/machinery/${id}/availability`).then((r) => r.data),
  addBlock: (id, payload) => api.post(`/machinery/${id}/availability`, payload).then((r) => r.data),
  reviews: (id) => api.get(`/machinery/${id}/reviews`).then((r) => r.data),
};

export const optimizationApi = {
  recommend: (payload) => api.post('/recommendations', payload).then((r) => r.data),
  estimatePrice: (payload) => api.post('/pricing/estimate', payload).then((r) => r.data),
  estimateRoute: (payload) => api.post('/routes/estimate', payload).then((r) => r.data),
};

export const bookingApi = {
  create: (payload, idempotencyKey) =>
    api.post('/bookings', payload, idempotencyKey ? { headers: { 'X-Idempotency-Key': idempotencyKey } } : undefined).then((r) => r.data),
  list: () => api.get('/bookings').then((r) => r.data),
  byId: (id) => api.get(`/bookings/${id}`).then((r) => r.data),
  updateStatus: (id, payload) => api.patch(`/bookings/${id}/status`, payload).then((r) => r.data),
  cancel: (id, reason) => api.post(`/bookings/${id}/cancel`, { reason }).then((r) => r.data),
  simulatePayment: (payload) => api.post('/payments/simulate', payload).then((r) => r.data),
};

export const engagementApi = {
  createReview: (payload) => api.post('/reviews', payload).then((r) => r.data),
  ownerReviews: () => api.get('/owner/reviews').then((r) => r.data),
  notifications: () => api.get('/notifications').then((r) => r.data),
  markRead: (id) => api.patch(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.post('/notifications/read-all'),
  createComplaint: (payload) => api.post('/complaints', payload).then((r) => r.data),
  listComplaints: () => api.get('/complaints').then((r) => r.data),
};

export const dashboardApi = {
  farmer: () => api.get('/farmer/dashboard').then((r) => r.data),
  owner: () => api.get('/owner/dashboard').then((r) => r.data),
  admin: () => api.get('/admin/dashboard').then((r) => r.data),
};

export const adminApi = {
  users: (role) => api.get('/admin/users', { params: role ? { role } : {} }).then((r) => r.data),
  setAccountStatus: (id, active, reason) => api.patch(`/admin/users/${id}/status`, { active, reason }).then((r) => r.data),
  verifyOwner: (userId, status, notes) => api.patch(`/admin/owners/${userId}/verify`, { status, notes }).then((r) => r.data),
  pendingMachinery: () => api.get('/admin/machinery/pending').then((r) => r.data),
  decideMachinery: (id, status, notes) => api.patch(`/admin/machinery/${id}/approval`, { status, notes }).then((r) => r.data),
  createCategory: (payload) => api.post('/admin/categories', payload).then((r) => r.data),
  updateCategory: (id, payload) => api.put(`/admin/categories/${id}`, payload).then((r) => r.data),
  resolveComplaint: (id, status, resolutionNotes) => api.patch(`/admin/complaints/${id}/resolve`, { status, resolutionNotes }).then((r) => r.data),
};

export default api;
