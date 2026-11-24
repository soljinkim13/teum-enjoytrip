import assert from 'node:assert/strict';
import {generatePlans} from '../02-frontend/js/features/recommendation/generatePlans.js';
import {EstimatedRouteProvider} from '../02-frontend/js/api/kakaoRoute.js';
import {buildMealPolicy,visitRole,isMeal,isCore,validatePlanComposition} from '../02-frontend/js/features/recommendation/mealPolicy.js';
import {selectBalancedCandidates} from '../02-frontend/js/features/recommendation/candidateSelector.js';

const origin={source:'manual',label:'서울시청 Mock',lat:37.5665,lng:126.978};
const make=(prefix,i,type,offset, title=`${prefix}${i}`)=>({id:`${prefix}${i}`,type,title,lat:origin.lat+offset+i*.00011,
  lng:origin.lng+offset+i*.00011,openInfo:{status:'unknown'},categoryPath:'서울 · 임시'});
const foods=Array.from({length:12},(_,i)=>make('food',i,'food',.0001,`음식점 ${i}`));
const cores=Array.from({length:10},(_,i)=>make('core',i,'culture',.004,`박물관 ${i}`));
const input={origin,tripSpan:'day',startAt:new Date('2026-10-15T10:30:00+09:00'),
  endAt:new Date('2026-10-15T14:00:00+09:00'), transport:'transit',returnMode:'origin',
  accommodation:false,moods:['문화']};
const policy=buildMealPolicy(input,[...foods,...cores]);
assert.equal(policy.requiredMeals,1,'Seoul 10:30-14:00 needs a lunch slot');
assert.equal(policy.maxMeals,1);
assert.equal(visitRole({type:'food',title:'서촌 카페',categoryPath:'서울 · 카페'}),'cafe');
assert.equal(visitRole({type:'food',title:'조용한 식당'}),'meal');
assert.equal(isCore(cores[0]),true);
assert.equal(isMeal(foods[0]),true);
const closeFoods=foods.map((place,i)=>({place,distanceM:i+1}));
const farCores=cores.map((place,i)=>({place,distanceM:500+i}));
const shortlist=selectBalancedCandidates([...closeFoods,...farCores],10,policy);
assert.ok(shortlist.filter((x)=>isCore(x.place)).length>=7,'stratified shortlist must reserve tourists');
assert.ok(shortlist.filter((x)=>isMeal(x.place)).length<=3,'food cannot take all slots');
const placeProvider={async getNearbyPlaces(){return [...foods,...cores];},async getFoodCandidates(){return foods;}};
const shared={input,placeProvider,routeProvider:new EstimatedRouteProvider()};
const baseline=await generatePlans({...shared,config:{seed:42,javaOptimization:false}});
assert.ok(baseline.length>=1,'Food-heavy data must still yield a tourist itinerary');
for(const plan of baseline){
  const inspection=validatePlanComposition(plan,policy);
  assert.equal(inspection.ok,true,inspection.reason);
  assert.ok(plan.composition.core>=1,'Tourist attraction must survive candidate filtering');
  assert.equal(plan.composition.meals,1,'Lunch meal count must be bounded to one');
  assert.ok(plan.returnAt<=input.endAt);
}
const offline=await generatePlans({...shared,config:{seed:42,javaOptimizerFetch:async()=>{throw Error('OFFLINE');}}});
assert.deepEqual(offline.map((p)=>p.places.map((x)=>x.place.id)),baseline.map((p)=>p.places.map((x)=>x.place.id)));
assert.ok(offline.every((p)=>p.algorithmDiagnostics.status==='fallback'));
const staleJava=await generatePlans({...shared,config:{seed:42,javaOptimizerFetch:async()=>({ok:true,json:async()=>({algorithm:'JAVA_BEAM_SEARCH_PLUS_2OPT',proposals:[]})})}});
assert.deepEqual(staleJava.map((p)=>p.places.map((x)=>x.place.id)),baseline.map((p)=>p.places.map((x)=>x.place.id)));
assert.ok(staleJava.every((p)=>p.algorithmDiagnostics.reason==='JAVA_ENGINE_VERSION_MISMATCH'),
  'Outdated Java endpoint must not masquerade as the fixed engine');
const onlyFoodProvider={async getNearbyPlaces(){return foods;},async getFoodCandidates(){return foods;}};
const invalid=await generatePlans({input,placeProvider:onlyFoodProvider,routeProvider:new EstimatedRouteProvider(),config:{javaOptimization:false}});
assert.equal(invalid.length,0,'Food-only recommendation must never be passed as a normal plan');
assert.equal(invalid.meta.reason,'NO_CORE_PLACES');
const shortInput={...input,startAt:new Date('2026-10-15T14:00:00+09:00'),endAt:new Date('2026-10-15T16:30:00+09:00')};
const noMealPolicy=buildMealPolicy(shortInput,[...foods,...cores]);
assert.equal(noMealPolicy.requiredMeals,0,'A short 14:00-16:30 trip must not force lunch');
const shortPlans=await generatePlans({input:shortInput,placeProvider,routeProvider:new EstimatedRouteProvider(),config:{javaOptimization:false}});
assert.ok(shortPlans.length>=1);
assert.ok(shortPlans.every((p)=>p.composition.meals===0 && p.composition.core>=1));
console.log(`Food balance regression PASS: original-case baseline=${baseline.length}, Java-offline=${offline.length}, no-core rejected, no-forced-meal=${shortPlans.length}`);
