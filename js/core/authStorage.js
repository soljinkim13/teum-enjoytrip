import { isServerMode, serverUser, setServerUser, initServerSession, serverRequest } from './serverApi.js';
export { initServerSession };
const USERS_KEY = 'teum.users.v1';
const SESSION_KEY = 'teum.session.v1';

export class AuthStorageError extends Error {
  constructor(message, code = 'AUTH_STORAGE_ERROR') {
    super(message);
    this.name = 'AuthStorageError';
    this.code = code;
  }
}

function storage() {
  if (!globalThis.localStorage) {
    throw new AuthStorageError('LocalStorage를 사용할 수 없습니다.', 'STORAGE_UNAVAILABLE');
  }
  return globalThis.localStorage;
}

function safeParse(key, fallback) {
  const raw = storage().getItem(key);
  if (!raw) return fallback;
  try {
    return JSON.parse(raw);
  } catch (error) {
    console.warn(`[AuthStorage] corrupted ${key}; reset`, error);
    storage().removeItem(key);
    return fallback;
  }
}

function save(key, value) {
  storage().setItem(key, JSON.stringify(value));
}

function normalizeEmail(email) {
  return String(email || '').trim().toLowerCase();
}

function id() {
  if (globalThis.crypto?.randomUUID) return globalThis.crypto.randomUUID();
  return `user-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export async function hashPassword(password) {
  if (!globalThis.crypto?.subtle) {
    throw new AuthStorageError('Web Crypto를 사용할 수 없습니다.', 'CRYPTO_UNAVAILABLE');
  }
  const bytes = new TextEncoder().encode(String(password));
  const digest = await crypto.subtle.digest('SHA-256', bytes);
  return [...new Uint8Array(digest)].map((byte) => byte.toString(16).padStart(2, '0')).join('');
}

export function getUsers() {
  if (isServerMode()) return serverUser() ? [serverUser()] : [];
  const users = safeParse(USERS_KEY, []);
  return Array.isArray(users) ? users : [];
}

export function getSession() {
  if (isServerMode()) return serverUser() ? { userId: serverUser().id } : null;
  const session = safeParse(SESSION_KEY, null);
  return session && typeof session === 'object' ? session : null;
}

export function clearSession() {
  if (isServerMode()) { setServerUser(null); return; }
  storage().removeItem(SESSION_KEY);
}

export function getCurrentUser() {
  if (isServerMode()) return serverUser();
  const session = getSession();
  if (!session?.userId) return null;
  const user = getUsers().find((item) => item.id === session.userId) || null;
  if (!user) clearSession();
  return user;
}

export async function createUser({ email, password, nickname }) {
  if (isServerMode()) return serverRequest('/auth/register', { method: 'POST', data: { email, password, nickname } });
  const normalizedEmail = normalizeEmail(email);
  const users = getUsers();
  if (users.some((user) => user.email === normalizedEmail)) {
    throw new AuthStorageError('이미 가입된 이메일입니다.', 'DUPLICATE_EMAIL');
  }

  const now = new Date().toISOString();
  const user = {
    id: id(),
    email: normalizedEmail,
    passwordHash: await hashPassword(password),
    nickname: String(nickname || '').trim(),
    createdAt: now,
    updatedAt: now,
  };

  users.push(user);
  save(USERS_KEY, users);
  return { ...user, passwordHash: undefined };
}

export async function login({ email, password }) {
  if (isServerMode()) { const user = await serverRequest('/auth/login', { method: 'POST', data: { email, password } }); setServerUser(user); return user; }
  const normalizedEmail = normalizeEmail(email);
  const user = getUsers().find((item) => item.email === normalizedEmail);
  if (!user) throw new AuthStorageError('이메일 또는 비밀번호가 올바르지 않습니다.', 'INVALID_CREDENTIALS');

  const passwordHash = await hashPassword(password);
  if (passwordHash !== user.passwordHash) {
    throw new AuthStorageError('이메일 또는 비밀번호가 올바르지 않습니다.', 'INVALID_CREDENTIALS');
  }

  const session = {
    userId: user.id,
    createdAt: new Date().toISOString(),
  };
  save(SESSION_KEY, session);
  return { ...user, passwordHash: undefined };
}

export async function logout() {
  if (isServerMode()) { await serverRequest('/auth/logout', { method: 'POST' }); setServerUser(null); return; }
  clearSession();
}

export async function updateCurrentUser({ email, nickname }) {
  if (isServerMode()) { const user = await serverRequest('/users/me', { method: 'PATCH', data: { email, nickname } }); setServerUser(user); return user; }
  const session = getSession();
  if (!session?.userId) throw new AuthStorageError('로그인이 필요합니다.', 'NOT_AUTHENTICATED');

  const users = getUsers();
  const index = users.findIndex((item) => item.id === session.userId);
  if (index < 0) {
    clearSession();
    throw new AuthStorageError('사용자 정보를 찾을 수 없습니다.', 'USER_NOT_FOUND');
  }

  const normalizedEmail = normalizeEmail(email ?? users[index].email);
  const duplicate = users.some((user, userIndex) => userIndex !== index && user.email === normalizedEmail);
  if (duplicate) throw new AuthStorageError('이미 가입된 이메일입니다.', 'DUPLICATE_EMAIL');

  users[index] = {
    ...users[index],
    email: normalizedEmail,
    nickname: String(nickname ?? users[index].nickname).trim(),
    updatedAt: new Date().toISOString(),
  };
  save(USERS_KEY, users);
  return { ...users[index], passwordHash: undefined };
}

export async function resetPasswordDemo({ email, newPassword }) {
  if (isServerMode()) throw new AuthStorageError('메일 인증 방식의 비밀번호 재설정은 준비 중입니다. 로그인한 계정은 마이페이지에서 변경할 수 있습니다.', 'RESET_UNAVAILABLE');
  const normalizedEmail = normalizeEmail(email);
  const users = getUsers();
  const index = users.findIndex((item) => item.email === normalizedEmail);
  if (index < 0) throw new AuthStorageError('가입된 이메일을 찾을 수 없습니다.', 'USER_NOT_FOUND');

  users[index] = {
    ...users[index],
    passwordHash: await hashPassword(newPassword),
    updatedAt: new Date().toISOString(),
  };
  save(USERS_KEY, users);
  return true;
}

export async function deleteCurrentUser(currentPassword) {
  if (isServerMode()) { await serverRequest('/users/me', { method: 'DELETE', data: { currentPassword } }); setServerUser(null); return; }
  const session = getSession();
  if (!session?.userId) throw new AuthStorageError('로그인이 필요합니다.', 'NOT_AUTHENTICATED');

  const users = getUsers();
  const nextUsers = users.filter((item) => item.id !== session.userId);
  save(USERS_KEY, nextUsers);
  clearSession();
}

export const AUTH_STORAGE_KEYS = Object.freeze({ USERS_KEY, SESSION_KEY });

export async function changeCurrentPassword({ currentPassword, newPassword }) {
  if (isServerMode()) return serverRequest('/users/me/password', { method: 'PATCH', data: { currentPassword, newPassword } });
  const user = getCurrentUser();
  if (!user) throw new AuthStorageError('로그인이 필요합니다.', 'NOT_AUTHENTICATED');
  return resetPasswordDemo({ email: user.email, newPassword });
}

export async function requestPasswordReset(email) {
  if (!isServerMode()) throw new AuthStorageError('서버 인증 모드에서 사용할 수 있습니다.', 'RESET_UNAVAILABLE');
  return serverRequest('/auth/password-reset/request', { method: 'POST', data: { email } });
}
export async function confirmPasswordReset(token, newPassword) {
  if (!isServerMode()) throw new AuthStorageError('서버 인증 모드에서 사용할 수 있습니다.', 'RESET_UNAVAILABLE');
  return serverRequest('/auth/password-reset/confirm', { method: 'POST', data: { token, newPassword } });
}
