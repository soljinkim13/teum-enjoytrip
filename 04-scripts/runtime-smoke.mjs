const base=(process.env.TEUM_BASE_URL||'http://localhost:4173').replace(/\/$/,'');
const required=['kakaoJavaScriptKey','hasKakaoRestApiKey','hasTourApiKey','tourApiProxyBaseUrl'];
try{
const r=await fetch(base+'/api/runtime-config');
if(!r.ok)throw new Error('HTTP '+r.status);
const config=await r.json();
for(const name of required)console.log(name+': '+(name==='kakaoJavaScriptKey'?(config[name]?'configured':'missing'):config[name]||'missing'));
if(!config.kakaoJavaScriptKey||!config.hasKakaoRestApiKey||!config.hasTourApiKey)process.exitCode=1;
const hidden=await fetch(base+'/.env.local');
if(hidden.status===403||hidden.status===404)console.log('Private env URL: blocked ('+hidden.status+')');
else {console.error('SECURITY WARNING: env path not blocked, HTTP '+hidden.status);process.exitCode=1;}
}catch(e){console.error('Cannot check server: '+e.message);process.exitCode=1;}
