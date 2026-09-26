import axios from 'axios';

const axiosClient = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

axiosClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('heliora_token') || localStorage.getItem('token');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && (error.response.status === 401 || error.response.status === 403)) {
      localStorage.removeItem('heliora_token');
      localStorage.removeItem('heliora_user');
      localStorage.removeItem('token');
      if (window.location.pathname !== '/login') {
        const message = encodeURIComponent('Session expired, please log in again.');
        window.location.href = `/login?message=${message}`;
      }
    }
    return Promise.reject(error);
  }
);

export default axiosClient;
