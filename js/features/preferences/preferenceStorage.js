import { normalizePreference } from './preferenceSchema.js';
import { isServerMode, serverRequest, serverUser } from '../../core/serverApi.js';

const STORAGE_KEY = 'teum.user_preferences.v1';
const serverPreferences = new Map();

// A page explicitly loads its server preference before using synchronous scoring code.
export async function loadUserPreference(userId) {
  if (!isServerMode()) return getUserPreference(userId);
  if (!userId || serverUser()?.id !== userId) return null;
  const { preference } = await serverRequest('/users/me/preferences');
  const normalized = preference ? normalizePreference(preference) : null;
  serverPreferences.set(userId, normalized);
  return normalized;
}

export function clearPreferenceCache() { serverPreferences.clear(); }

function safeRead() {
  try {
    const raw = globalThis.localStorage?.getItem(STORAGE_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : {};
  } catch (error) {
    console.warn('[PreferenceStorage] corrupted preference storage; reset', error);
    try { globalThis.localStorage?.removeItem(STORAGE_KEY); } catch {}
    return {};
  }
}

function write(value) {
  globalThis.localStorage?.setItem(STORAGE_KEY, JSON.stringify(value));
}

export function getUserPreference(userId) {
  if (!userId) return null;
  if (isServerMode()) return serverUser()?.id === userId ? serverPreferences.get(userId) || null : null;
  const stored = safeRead()[userId];
  return stored ? normalizePreference(stored) : null;
}

export function hasCompletedPreference(userId) {
  return Boolean(getUserPreference(userId)?.completed);
}

export function saveUserPreference(userId, preference) {
  if (!userId) throw new Error('userId가 필요합니다.');
  if (isServerMode()) {
    if (serverUser()?.id !== userId) throw new Error('현재 로그인한 회원의 취향만 저장할 수 있습니다.');
    return serverRequest('/users/me/preferences', { method:'POST', data:{ ...normalizePreference(preference), completed:true } })
      .then((saved) => { const normalized = normalizePreference(saved); serverPreferences.set(userId, normalized); return normalized; });
  }
  const all = safeRead();
  const now = new Date().toISOString();
  const previous = all[userId];
  const normalized = normalizePreference({
    ...preference,
    completed: true,
    createdAt: previous?.createdAt || now,
    updatedAt: now,
  });
  all[userId] = normalized;
  write(all);
  return normalized;
}

export function deleteUserPreference(userId) {
  if (!userId) return false;
  if (isServerMode()) {
    serverPreferences.delete(userId);
    if (serverUser()?.id !== userId) return false;
    return serverRequest('/users/me/preferences', { method:'DELETE' }).then(() => true);
  }
  const all = safeRead();
  if (!(userId in all)) return false;
  delete all[userId];
  write(all);
  return true;
}

export const PREFERENCE_STORAGE_KEY = STORAGE_KEY;
