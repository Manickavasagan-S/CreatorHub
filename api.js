// Talks to the Spring Boot backend. Requests go to /api, which the Vite dev server forwards to the backend (see vite.config.js).

const tokenKey = 'ch-token';
const userKey = 'ch-user';

export function currentUser() {
  try { return JSON.parse(sessionStorage.getItem(userKey)); } catch { return null; }
}

function startSession(token, user) {
  sessionStorage.setItem(tokenKey, token);
  sessionStorage.setItem(userKey, JSON.stringify(user));
}

function endSession() {
  sessionStorage.removeItem(tokenKey);
  sessionStorage.removeItem(userKey);
}

async function send(path, { method = 'GET', body, token } = {}) {
  const headers = {};
  if (token) headers.Authorization = 'Bearer ' + token;
  let payload;
  if (body instanceof FormData) {
    payload = body; // the browser sets the multipart boundary itself
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = typeof body === 'string' ? body : JSON.stringify(body);
  }
  let response;
  try {
    response = await fetch('/api' + path, { method, headers, body: payload });
  } catch {
    throw new Error('Could not reach the server. Check that the backend is running.');
  }
  const text = await response.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { /* not JSON */ }
  if (!response.ok) {
    const error = new Error(data?.message || 'Something went wrong (' + response.status + ').');
    error.status = response.status;
    throw error;
  }
  return data;
}

export async function signIn(login, password) {
  const { token, user } = await send('/auth/login', { method: 'POST', body: { login, password } });
  startSession(token, user);
  return user;
}

// Creates a customer or creator account, then signs it in
export async function register({ name, username, email, password, role }) {
  const { token, user } = await send('/auth/register', { method: 'POST', body: { name, username, email, password, role } });
  startSession(token, user);
  return user;
}

export function signOut() {
  const token = sessionStorage.getItem(tokenKey);
  endSession();
  if (token) send('/auth/logout', { method: 'POST', token }).catch(() => {});
}

export async function api(path, options = {}) {
  const token = sessionStorage.getItem(tokenKey);
  if (!token) throw new Error('Sign in to continue.');
  const method = (options.method || 'GET').toUpperCase();
  try {
    const result = await send(path, { method, body: options.body, token });
    // Keep the saved account details current (name changes, verification)
    if (String(path).split('?')[0].replace(/^\/api(?=\/)/, '') === '/profile' && result?.id) {
      sessionStorage.setItem(userKey, JSON.stringify(result));
    }
    return result;
  } catch (error) {
    if (error.status === 401) {
      endSession();
      window.dispatchEvent(new Event('storage')); // App listens for this and shows the sign-in page
    }
    throw error;
  }
}
