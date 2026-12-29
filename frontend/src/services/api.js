import axios from 'axios';

const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080';

const api = axios.create({
  baseURL: API_BASE,
  timeout: 90000,
});

export const warmUpBackend = () => {
  api.get('/health').catch(() => {});
};

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('cr_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('cr_token');
      localStorage.removeItem('cr_user');
    }
    return Promise.reject(err);
  }
);

export const authApi = {
  register: (payload) => api.post('/api/auth/register', payload).then((r) => r.data),
  login: (payload) => api.post('/api/auth/login', payload).then((r) => r.data),
  me: () => api.get('/api/auth/me').then((r) => r.data),
  updateProfile: (payload) => api.put('/api/auth/profile', payload).then((r) => r.data),
  resetPassword: (payload) => api.post('/api/auth/reset-password', payload).then((r) => r.data),
};

export const reviewApi = {
  submitSnippet: (payload) => api.post('/api/reviews/snippet', payload).then((r) => r.data),
  uploadFiles: (projectName, files) => {
    const formData = new FormData();
    formData.append('projectName', projectName || 'Uploaded Project');
    for (const file of files) {
      formData.append('files', file);
    }
    return api
      .post('/api/reviews/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data);
  },
  list: (q = '') =>
    api.get('/api/reviews', { params: q ? { q } : {} }).then((r) => r.data),
  getById: (id) => api.get(`/api/reviews/${id}`).then((r) => r.data),
  remove: (id) => api.delete(`/api/reviews/${id}`).then((r) => r.data),
  exportReport: async (id, format) => {
    const ext = format === 'markdown' ? 'md' : format;
    const response = await api.get(`/api/reviews/${id}/export/${format}`, {
      responseType: 'blob',
    });
    const url = window.URL.createObjectURL(new Blob([response.data]));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `code-review-${id}.${ext}`);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};

export default api;
