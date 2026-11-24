// Server-only session transport. No authentication secrets or passwords are stored in LocalStorage.
export const isServerMode = () => globalThis.__TEUM_BACKEND__ === true;
let currentUser = null;
let csrfToken = null;
let initialization = null;
const base = () => `${globalThis.__TEUM_CONTEXT__ || ''}/api`;
export function serverUser() { return currentUser; }
export function clearServerSession() { currentUser = null; csrfToken = null; initialization = null; }
export function setServerUser(user) { if (user == null) clearServerSession(); else currentUser = user; }
export async function initServerSession() {
  if (!isServerMode()) return null;
  if (!initialization) initialization = fetch(`${base()}/auth/session`, { credentials: 'same-origin', cache: 'no-store' })
    .then(async (response) => {
      if (!response.ok) throw new Error('서버 세션을 확인할 수 없습니다.');
      const data = await response.json();
      csrfToken = data.csrfToken;
      currentUser = data.authenticated ? data.user : null;
      return currentUser;
    }).catch((error) => { initialization = null; throw error; });
  return initialization;
}
export async function serverRequest(endpoint, { method = 'GET', data, signal } = {}) {
  if (!isServerMode()) throw new Error('Servlet 서버 모드에서만 호출할 수 있습니다.');
  await initServerSession();
  const response = await fetch(`${base()}${endpoint}`, {
    method,
    credentials: 'same-origin',
    cache: 'no-store',
    ...(signal ? { signal } : {}),
    headers: { Accept: 'application/json', ...(method !== 'GET' ? { 'Content-Type': 'application/json', 'X-CSRF-Token': csrfToken } : {}) },
    ...(data === undefined ? {} : { body: JSON.stringify(data) }),
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(result.message || '요청을 처리하지 못했습니다.');
    error.code = result.error || 'SERVER_ERROR';
    error.status = response.status;
    throw error;
  }
  if (endpoint === '/auth/logout') clearServerSession();
  return result;
}
