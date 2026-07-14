/* ==========================================================================
   HomieMatch AI - API client
   Vanilla fetch wrapper: attaches JWT, retries once on 401 after refreshing
   the access token, and normalizes error messages from the backend's
   standard ApiError shape.
   ========================================================================== */

const API_BASE = window.HOMIEMATCH_API_BASE || 'http://localhost:8080/api';
const WS_BASE = window.HOMIEMATCH_WS_BASE || 'ws://localhost:8080/ws';
const AUTH_STORAGE_KEY = 'homiematch_auth';

const Auth = {
  get() {
    try {
      return JSON.parse(localStorage.getItem(AUTH_STORAGE_KEY) || 'null');
    } catch (e) {
      return null;
    }
  },
  set(auth) {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(auth));
  },
  clear() {
    localStorage.removeItem(AUTH_STORAGE_KEY);
  },
  isLoggedIn() {
    return !!Auth.get()?.accessToken;
  },
  role() {
    return Auth.get()?.role || null;
  },
  userId() {
    return Auth.get()?.userId || null;
  },
  fullName() {
    return Auth.get()?.fullName || '';
  },
};

async function apiFetch(path, options = {}, _isRetry = false) {
  const auth = Auth.get();
  const headers = Object.assign({}, options.headers || {});
  const isFormData = options.body instanceof FormData;
  if (!isFormData && options.body && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json';
  }
  if (auth?.accessToken) {
    headers['Authorization'] = 'Bearer ' + auth.accessToken;
  }

  const response = await fetch(API_BASE + path, {
    ...options,
    headers,
  });

  if (response.status === 401 && auth?.refreshToken && !_isRetry) {
    const refreshed = await tryRefresh(auth.refreshToken);
    if (refreshed) {
      return apiFetch(path, options, true);
    }
    Auth.clear();
    window.location.href = '/login.html';
    throw new Error('Session expired. Please log in again.');
  }

  if (response.status === 204) return null;

  const text = await response.text();
  const data = text ? JSON.parse(text) : null;

  if (!response.ok) {
    const message = data?.message || 'Something went wrong. Please try again.';
    const details = data?.details ? ' ' + data.details.join(' ') : '';
    throw new Error(message + details);
  }

  return data;
}

async function tryRefresh(refreshToken) {
  try {
    const res = await fetch(API_BASE + '/auth/refresh', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken }),
    });
    if (!res.ok) return false;
    const data = await res.json();
    Auth.set(data);
    return true;
  } catch (e) {
    return false;
  }
}

const Api = {
  get: (path) => apiFetch(path, { method: 'GET' }),
  post: (path, body) => apiFetch(path, { method: 'POST', body: body !== undefined ? JSON.stringify(body) : undefined }),
  put: (path, body) => apiFetch(path, { method: 'PUT', body: JSON.stringify(body) }),
  patch: (path) => apiFetch(path, { method: 'PATCH' }),
  del: (path) => apiFetch(path, { method: 'DELETE' }),
  upload: (path, formData) => apiFetch(path, { method: 'POST', body: formData }),
};
