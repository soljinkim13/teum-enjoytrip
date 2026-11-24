import assert from 'node:assert/strict';
import { createUser, login, getCurrentUser, logout, initServerSession } from '../02-frontend/js/core/authStorage.js';
import { saveTripAsync, listTripsAsync, getTripAsync, deleteTripAsync } from '../02-frontend/js/core/tripStorage.js';

globalThis.__TEUM_BACKEND__ = true;
globalThis.__TEUM_CONTEXT__ = '';
const calls=[];
const user={id:'uuid-server-a',email:'one@example.com',nickname:'테스트'};
const trip={id:'trip-uuid',ownerUserId:user.id,createdAt:'2026-10-30T00:00:00Z',plannerInput:{},plan:{title:'테스트',places:[]}};
function reply(body,status=200){return {ok:status>=200&&status<300,status,json:async()=>body};}
globalThis.fetch=async (url,options={})=>{
  calls.push({url,options});
  if(url==='/api/auth/session')return reply({csrfToken:'csrf-token',authenticated:false,user:{}});
  if(url==='/api/auth/register')return reply(user,201);
  if(url==='/api/auth/login')return reply(user);
  if(url==='/api/auth/logout')return reply({ok:true});
  if(url==='/api/trips'&&options.method==='POST')return reply(trip,201);
  if(url==='/api/trips'&&options.method==='GET')return reply([trip]);
  if(url==='/api/trips/trip-uuid'&&options.method==='GET')return reply(trip);
  if(url==='/api/trips/trip-uuid'&&options.method==='DELETE')return reply({ok:true});
  throw new Error(`unexpected ${options.method} ${url}`);
};
await initServerSession();
assert.equal(getCurrentUser(),null);
assert.deepEqual(await createUser({email:user.email,password:'12345678',nickname:user.nickname}),user);
assert.deepEqual(await login({email:user.email,password:'12345678'}),user);
assert.equal(getCurrentUser().id,user.id);
assert.equal((await saveTripAsync({ownerUserId:user.id,plannerInput:{},plan:{places:[]}})).id,trip.id);
assert.equal((await listTripsAsync({ownerUserId:user.id})).length,1);
assert.equal((await getTripAsync(trip.id,{ownerUserId:user.id})).id,trip.id);
await deleteTripAsync(trip.id,{ownerUserId:user.id});
const saves=calls.find(c=>c.url==='/api/trips'&&c.options.method==='POST');
assert.equal(JSON.parse(saves.options.body).ownerUserId,undefined,'client owner must not be trusted');
assert.equal(saves.options.headers['X-CSRF-Token'],'csrf-token');
await logout();
assert.equal(getCurrentUser(),null);
console.log('Servlet frontend adapter integration: PASS (CSRF, session, trip ownership)');
