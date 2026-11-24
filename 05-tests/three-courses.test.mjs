import assert from 'node:assert/strict';
import { generatePlans } from '../02-frontend/js/features/recommendation/generatePlans.js';
import { mockPlaceProvider } from '../02-frontend/js/mocks/tourApi.mock.js';
import { EstimatedRouteProvider } from '../02-frontend/js/api/kakaoRoute.js';
import { buildMealPolicy, validatePlanComposition } from '../02-frontend/js/features/recommendation/mealPolicy.js';

const sites = [
  { label:'서울 시청', lat:37.5665, lng:126.978 },
  { label:'광주 문화전당', lat:35.1466, lng:126.9199 },
];
let scenarios=0;
const examples=[];
for (const site of sites) {
  for (const hour of [9,10,11,12,13,14,15,16]) {
    for (const duration of [2.5,3,4,5,6,8,10]) {
      if (hour+duration>23) continue;
      const startAt=new Date(`2026-10-15T${String(hour).padStart(2,'0')}:00:00+09:00`);
      const input={origin:{...site,source:'manual'},tripSpan:'day',startAt,
        endAt:new Date(startAt.getTime()+duration*60*60*1000),transport:'transit',returnMode:'origin',accommodation:false,moods:['문화']};
      const plans=await generatePlans({input,placeProvider:mockPlaceProvider,
        routeProvider:new EstimatedRouteProvider(),config:{seed:42,javaOptimization:false}});
      assert.equal(plans.length,3,`${site.label}, ${hour}:00, ${duration}h: should return 3 viable courses`);
      assert.deepEqual(plans.map((p)=>p.strategyId),['signature','focus','discovery']);
      const signatures=new Set();
      for(const plan of plans) {
        assert.ok(plan.returnAt<=input.endAt,'All returned courses must meet travel deadline');
        const policy=buildMealPolicy(input,await mockPlaceProvider.getNearbyPlaces({lat:site.lat,lng:site.lng,radius:22000,size:36}));
        assert.equal(validatePlanComposition(plan,policy).ok,true);
        const key=[...plan.places.map((entry)=>entry.place.id)].sort().join(',');
        assert.ok(!signatures.has(key),'All three should have different place sets');
        signatures.add(key);
      }
      assert.equal(plans.meta.requestedCourseCount,3);
      assert.equal(plans.meta.generatedCourseCount,3);
      assert.equal(plans.meta.incompleteCourseCount,0);
      scenarios++;
      if ((site.label==='서울 시청'&&hour===10&&duration===2.5)
        || (site.label==='서울 시청'&&hour===11&&duration===8)
        || (site.label==='광주 문화전당'&&hour===13&&duration===6)) {
        examples.push({city:site.label,hour,duration,
          courses:plans.map((p)=>({strategy:p.strategyId,places:p.places.map((entry)=>entry.place.title),recovery:p.courseRecovery||null}))});
      }
    }
  }
}
console.log(`Three-course regression PASS: ${scenarios} city/time examples; no duplicate place sets and constraints respected`);
console.log(JSON.stringify(examples,null,2));
