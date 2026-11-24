import assert from 'node:assert/strict';
import { mockPlaceProvider } from '../02-frontend/js/mocks/tourApi.mock.js';
import { EstimatedRouteProvider } from '../02-frontend/js/api/kakaoRoute.js';
import { generatePlans } from '../02-frontend/js/features/recommendation/generatePlans.js';

const endpoint=process.env.TEUM_ALGORITHM_ENDPOINT || 'http://127.0.0.1:4173/api/algorithm/optimize';
const input={
  origin:{source:'manual',label:'서울시청',lat:37.5665,lng:126.9780}, tripSpan:'day',
  startAt:new Date('2026-10-02T14:00:00+09:00'),endAt:new Date('2026-10-02T19:00:00+09:00'),
  transport:'transit',returnMode:'origin',accommodation:false,moods:['산책','문화'],
};
const baseline=await generatePlans({ input, placeProvider:mockPlaceProvider,
  routeProvider:new EstimatedRouteProvider(),config:{ seed:42,javaOptimization:false } });
const optimized=await generatePlans({input, placeProvider:mockPlaceProvider,
  routeProvider:new EstimatedRouteProvider(),config:{ seed:42,javaOptimizerFetch:fetch,javaOptimizerEndpoint:endpoint,logJavaFallback:true } });
assert.equal(baseline.length,3);
assert.equal(optimized.length,3);
assert.ok(optimized.some(p=>p.algorithmOptimization?.engine==='java'),'Must adopt at least one verified Java result');
for(const plan of optimized) {
  assert.ok(plan.returnAt <= input.endAt,'Deadline must hold');
  assert.equal(new Set(plan.places.map(p=>p.place.id)).size,plan.places.length,'No duplicate visit');
  assert.ok(plan.totalDurationMin>0);
  if(plan.algorithmOptimization) {
    assert.equal(plan.algorithmOptimization.verified,true);
    assert.ok(plan.algorithmOptimization.finalScore > plan.algorithmOptimization.baselineScore);
  }
}
// Failure of the Java service must not break the original travel generator.
const fallback=await generatePlans({input,placeProvider:mockPlaceProvider,
  routeProvider:new EstimatedRouteProvider(),config:{seed:42,javaOptimizerFetch:async()=>{throw Error('OFFLINE')}}});
assert.deepEqual(fallback.map(p=>p.places.map(x=>x.place.id)),baseline.map(p=>p.places.map(x=>x.place.id)));
// Overnight is now optimized as Day 1 -> lodging and lodging -> Day 2 -> origin.
// Both segments must survive the existing route/lodging validator.
const overnight={ ...input,tripSpan:'overnight',accommodation:true,
  startAt:new Date('2026-10-02T14:00:00+09:00'),endAt:new Date('2026-10-03T19:00:00+09:00') };
const overnightPlans=await generatePlans({input:overnight,placeProvider:mockPlaceProvider,
  routeProvider:new EstimatedRouteProvider(),config:{seed:42,javaOptimizerFetch:fetch,javaOptimizerEndpoint:endpoint}});
assert.ok(overnightPlans.length);
assert.ok(overnightPlans.every(p=>p.lodging && p.dayCount===2));
assert.equal(overnightPlans.meta.javaDiagnostics.attempted,overnightPlans.length);
assert.ok(overnightPlans.every(p=>p.returnAt<=overnight.endAt));
assert.ok(overnightPlans.every(p=>p.day2StartAt.toLocaleTimeString('en-GB',{timeZone:'Asia/Seoul',hour:'2-digit',minute:'2-digit'})==='09:30'));
console.log(`Java integration PASS: day-adopted=${optimized.filter(p=>p.algorithmOptimization).length}/3, overnight-attempted=${overnightPlans.meta.javaDiagnostics.attempted}, fallback PASS`);
