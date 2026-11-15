// Legacy fallback for browser-only fixtures; not needed for Node or Tomcat.
// Real credentials belong in root .env.local and are served by the server-side proxy.
export const TEUM_KEYS = {
  kakaoJavaScriptKey: '',
  kakaoRestApiKey: '',
  kakaoApiProxyBaseUrl: '',
  hasKakaoRestApiKey: false,
};
export const DATA_GO_KR_API_KEY = 'YOUR_DATA_GO_KR_DECODING_KEY';
