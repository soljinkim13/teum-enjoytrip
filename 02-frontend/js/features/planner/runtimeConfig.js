let cached;

async function loadFileConfig() {
  if (globalThis.TEUM_KEYS) return globalThis.TEUM_KEYS;
  try {
    const module = await import('../../config/keys.local.js');
    return module.TEUM_KEYS || {};
  } catch {
    const module = await import('../../config/keys.example.js');
    return module.TEUM_KEYS || {};
  }
}

async function loadServerConfig() {
  if (!globalThis.location || !/^https?:$/.test(globalThis.location.protocol)) return {};
  try {
    const response = await fetch(`${globalThis.__TEUM_CONTEXT__ || ''}/api/runtime-config`, { headers: { Accept: 'application/json' }, cache: 'no-store' });
    if (!response.ok) return {};
    const contentType = response.headers.get('content-type') || '';
    if (!contentType.includes('application/json')) return {};
    return await response.json();
  } catch {
    return {};
  }
}

export async function getRuntimeKeys() {
  if (cached) return cached;
  const serverConfig = await loadServerConfig();
  // On a running Node or Servlet server, all keys come from runtime config and server proxies.
  // Never request a browser key file containing REST or TourAPI secrets.
  const fileConfig = (serverConfig.tourApiProxyBaseUrl || serverConfig.kakaoApiProxyBaseUrl) ? {} : await loadFileConfig();
  cached = { ...fileConfig, ...serverConfig };
  return cached;
}
