import apiClient from './apiClient';

export const authApi = {
  signup: (payload) => apiClient.post('/auth/signup', payload).then((r) => r.data),
  login: (payload) => apiClient.post('/auth/login', payload).then((r) => r.data),
  verifyEmail: (token) => apiClient.post('/auth/verify-email', { token }).then((r) => r.data),
  resendVerification: (email) =>
    apiClient.post('/auth/resend-verification', { email }).then((r) => r.data),
};

export const dashboardApi = {
  getSummary: () => apiClient.get('/dashboard').then((r) => r.data),
};

export const categoryApi = {
  list: (type) =>
    apiClient.get('/categories', { params: type ? { type } : {} }).then((r) => r.data),
  create: (payload) => apiClient.post('/categories', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/categories/${id}`, payload).then((r) => r.data),
  remove: (id, reassignToCategoryId) =>
    apiClient
      .delete(`/categories/${id}`, {
        params: reassignToCategoryId ? { reassignToCategoryId } : {},
      })
      .then((r) => r.data),
};

export const incomeApi = {
  list: (params) => apiClient.get('/income', { params }).then((r) => r.data),
  getById: (id) => apiClient.get(`/income/${id}`).then((r) => r.data),
  create: (payload) => apiClient.post('/income', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/income/${id}`, payload).then((r) => r.data),
  remove: (id) => apiClient.delete(`/income/${id}`).then((r) => r.data),
};

export const expenseApi = {
  list: (params) => apiClient.get('/expense', { params }).then((r) => r.data),
  getById: (id) => apiClient.get(`/expense/${id}`).then((r) => r.data),
  create: (payload) => apiClient.post('/expense', payload).then((r) => r.data),
  update: (id, payload) => apiClient.put(`/expense/${id}`, payload).then((r) => r.data),
  remove: (id) => apiClient.delete(`/expense/${id}`).then((r) => r.data),
};

export const transactionApi = {
  filter: (params) => apiClient.get('/transactions', { params }).then((r) => r.data),
};

export const reportApi = {
  download: async (reportType, params = {}) => {
    const response = await apiClient.get(`/reports/${reportType}/download`, {
      params,
      responseType: 'blob',
    });
    return response;
  },
  email: (reportType, params = {}) =>
    apiClient.post(`/reports/${reportType}/email`, null, { params }).then((r) => r.data),
};

export const profileApi = {
  get: () => apiClient.get('/profile').then((r) => r.data),
  update: (payload) => apiClient.put('/profile', payload).then((r) => r.data),
  uploadPhoto: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return apiClient
      .post('/profile/photo', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data);
  },
  getPhotoBlob: () =>
    apiClient.get('/profile/photo', { responseType: 'blob' }).then((r) => r.data),
  deletePhoto: () => apiClient.delete('/profile/photo').then((r) => r.data),
  changePassword: (payload) =>
    apiClient.put('/profile/password', payload).then((r) => r.data),
};
