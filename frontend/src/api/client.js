import axios from 'axios';

const MUTATING_METHODS = new Set(['post', 'put', 'patch', 'delete']);

export const api = axios.create({
  baseURL: '/api',
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
});

let csrfRequestPromise = null;

function hasXsrfCookie() {
  if (typeof document === 'undefined') return true;
  return document.cookie.split(';').some((part) => part.trim().startsWith('XSRF-TOKEN='));
}

api.interceptors.request.use(async (config) => {
  const method = (config.method || 'get').toLowerCase();
  if (MUTATING_METHODS.has(method) && !hasXsrfCookie()) {
    if (!csrfRequestPromise) {
      csrfRequestPromise = axios
        .get('/api/auth/csrf', { withCredentials: true })
        .finally(() => {
          csrfRequestPromise = null;
        });
    }
    await csrfRequestPromise;
  }
  return config;
});
