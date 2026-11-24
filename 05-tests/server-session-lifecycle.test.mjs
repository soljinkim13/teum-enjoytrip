import assert from 'node:assert/strict';
const calls=[];
let nextSession='guest';
globalThis.__TEUM_BACKEND__=true;
globalThis.__TEUM_CONTEXT__='';
globalThis.fetch=async(url, options={})=>{
  calls.push({url, options});
  if(url.endsWith('/auth/session')) return {ok:true,json:async()=>({authenticated:nextSession==='user', user:nextSession==='user'?{id:'uid'}:{},csrfToken:'csrf-'+calls.length})};
  if(url.endsWith('/auth/login')) {nextSession='user';return {ok:true,json:async()=>({id:'uid'})};}
  if(url.endsWith('/auth/logout')) {nextSession='guest';return {ok:true,json:async()=>({ok:true})};}
  return {ok:true,json:async()=>({ok:true})};
};
const server=await import('../02-frontend/js/core/serverApi.js');
await server.initServerSession();
assert.equal(server.serverUser(),null);
const login=await server.serverRequest('/auth/login',{method:'POST',data:{email:'one@example.com',password:'long-password'}});
server.setServerUser(login);
assert.equal(server.serverUser().id,'uid');
await server.serverRequest('/auth/logout',{method:'POST'});
server.clearServerSession();
assert.equal(server.serverUser(),null);
await server.initServerSession();
assert.equal(calls.filter(c=>c.url.endsWith('/auth/session')).length,2,'new session fetch after logout');
assert.equal(server.serverUser(),null);
console.log('Session cache lifecycle: PASS');
