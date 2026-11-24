import assert from 'node:assert/strict';
import { mockPlaceProvider } from '../02-frontend/js/mocks/tourApi.mock.js';
import { EstimatedRouteProvider } from '../02-frontend/js/api/kakaoRoute.js';
import { generatePlans } from '../02-frontend/js/features/recommendation/generatePlans.js';
const endpoint=process.env.TEUM_ALGORITHM_ENDPOINT || 'http://127.0.0.1:8898/optimize';
const origin={source:'manual',label:'서울시청',lat:37.5665,lng:126.9780};
const common={origin,transport:'transit',moods:['산책','문화'],returnMode:'origin'};
const cases=[
  {name:'day-lodging',input:{...common,tripSpan:'day',accommodation:true,startAt:new Date('2026-10-15T10:00:00+09:00'),endAt:new Date('2026-10-15T20:00:00+09:00')}},
  {name:'overnight',input:{...common,tripSpan:'overnight',accommodation:true,startAt:new Date('2026-10-15T10:00:00+09:00'),endAt:new Date('2026-10-16T19:00:00+09:00')}},
];
for (const {name,input} of cases) {
  const base=await generatePlans({input,placeProvider:mockPlaceProvider,routeProvider:new EstimatedRouteProvider(),config:{seed:42,javaOptimization:false}});
  const plans=await generatePlans({input,placeProvider:mockPlaceProvider,routeProvider:new EstimatedRouteProvider(),config:{seed:42,javaOptimizerFetch:fetch,javaOptimizerEndpoint:endpoint,logJavaFallback:true}});
  assert.ok(base.length>0,`${name}: baseline missing`);
  assert.equal(plans.length,base.length,`${name}: lost a recommendation`);
  assert.ok(plans.meta.javaDiagnostics.attempted>=1,`${name}: Java not attempted`);
  assert.equal(plans.meta.javaDiagnostics.failed,0,`${name}: Java failed: ${JSON.stringify(plans.meta.javaDiagnostics)}`);
  assert.ok(plans.meta.javaDiagnostics.accepted>0,`${name}: expected at least one improved Java proposal`);
  const disabled=await generatePlans({input,placeProvider:mockPlaceProvider,routeProvider:new EstimatedRouteProvider(),
    config:{seed:42,javaOptimizerFetch:async()=>{throw Error('JAVA_OFFLINE')}}});
  assert.deepEqual(disabled.map(p=>p.places.map(x=>x.place.id)),base.map(p=>p.places.map(x=>x.place.id)),`${name}: fallback changed the original itinerary`);
  assert.ok(disabled.every(p=>p.algorithmDiagnostics?.status==='fallback'),`${name}: fallback diagnosis is hidden`);
  for (const plan of plans) {
    assert.ok(plan.lodging,`${name}: lodging lost`);
    assert.equal(new Set(plan.places.map(entry=>entry.place.id)).size,plan.places.length,`${name}: duplicate places`);
    assert.ok(plan.returnAt<=input.endAt,`${name}: late return`);
    if(name==='overnight') {
      assert.equal(plan.dayCount,2);
      assert.ok(plan.places.some(entry=>entry.day===1)&&plan.places.some(entry=>entry.day===2),'both days populated');
      assert.ok(plan.lodgingArrivalAt<=new Date('2026-10-15T22:30:00+09:00'),'lodging late');
      assert.equal(plan.day2StartAt.toISOString(),'2026-10-16T00:30:00.000Z','day 2 must begin at 09:30 Korea time');
      assert.equal(plan.composition.meals,2,'overnight should retain the two required meals');
      for (const meal of plan.places.filter(e=>e.place.type==='food' && e.place.title&&!/카페|커피|티룸|디저트/.test(e.place.title))) {
        const mins=Number(new Intl.DateTimeFormat('en-GB',{timeZone:'Asia/Seoul',hour:'2-digit',minute:'2-digit',hourCycle:'h23'}).format(meal.arriveAt).slice(0,2))*60 + Number(new Intl.DateTimeFormat('en-GB',{timeZone:'Asia/Seoul',hour:'2-digit',minute:'2-digit',hourCycle:'h23'}).format(meal.arriveAt).slice(3,5));
        assert.ok((mins>=690&&mins<=870)||(mins>=1050&&mins<=1230),'overnight meal outside lunch/dinner window');
      }
    }
    if(plan.algorithmOptimization)assert.equal(plan.algorithmOptimization.verified,true);
  }
  const status=plans.map(p=>`${p.strategyId}:${p.algorithmDiagnostics?.status}`).join(',');
  console.log(`${name}: baseline=${base.length} resulting=${plans.length} attempts=${plans.meta.javaDiagnostics.attempted} accepted=${plans.meta.javaDiagnostics.accepted} statuses=${status}`);
}
