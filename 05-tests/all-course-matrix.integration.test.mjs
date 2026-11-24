import assert from 'node:assert/strict';
import { generatePlans } from '../02-frontend/js/features/recommendation/generatePlans.js';
import { mockPlaceProvider } from '../02-frontend/js/mocks/tourApi.mock.js';
import { EstimatedRouteProvider } from '../02-frontend/js/api/kakaoRoute.js';
const endpoint=process.env.TEUM_ALGORITHM_ENDPOINT || 'http://127.0.0.1:4173/api/algorithm/optimize';
const cities=[{name:'Seoul',lat:37.5665,lng:126.978},{name:'Gwangju',lat:35.1466,lng:126.9199}];
const modes=[
 {name:'day-5h',tripSpan:'day',accommodation:false,hour:10,duration:5},
 {name:'day-lodging-9h',tripSpan:'day',accommodation:true,hour:10,duration:9},
 {name:'overnight-33h',tripSpan:'overnight',accommodation:true,hour:10,duration:33},
 {name:'overnight-29h',tripSpan:'overnight',accommodation:true,hour:14,duration:29},
];
let tested=0,adopted=0;
for(const city of cities)for(const mode of modes){
 const startAt=new Date(`2026-10-15T${String(mode.hour).padStart(2,'0')}:00:00+09:00`);
 const input={origin:{lat:city.lat,lng:city.lng,label:city.name},tripSpan:mode.tripSpan,
   accommodation:mode.accommodation,startAt,endAt:new Date(startAt.getTime()+mode.duration*3600000),
   transport:'transit',returnMode:'origin',moods:['산책','문화']};
 const plans=await generatePlans({input,placeProvider:mockPlaceProvider,routeProvider:new EstimatedRouteProvider(),
   config:{seed:42,javaOptimizerFetch:fetch,javaOptimizerEndpoint:endpoint,logJavaFallback:true}});
 assert.equal(plans.length,3,`${city.name}/${mode.name}: missing courses`);
 assert.equal(plans.meta.javaDiagnostics.attempted,3,`${city.name}/${mode.name}: Java must evaluate each strategy`);
 assert.equal(plans.meta.javaDiagnostics.failed,0,`${city.name}/${mode.name}: Java request failed`);
 for(const p of plans){
   assert.ok(p.returnAt<=input.endAt,'Late return');
   assert.ok(new Set(p.places.map(e=>e.place.id)).size===p.places.length,'Duplicate places');
   assert.ok(p.composition.core>=1,'No tourist attraction');
   if(mode.accommodation) assert.ok(p.lodging,'Lodging missing');
   if(mode.tripSpan==='overnight') {
     assert.equal(p.day2StartAt.toLocaleTimeString('en-GB',{timeZone:'Asia/Seoul',hour:'2-digit',minute:'2-digit'}),'09:30');
     assert.ok(p.places.some(e=>e.day===1)&&p.places.some(e=>e.day===2),'Missing overnight day');
   }
   if(p.algorithmOptimization?.verified) adopted++;
 }
 tested++;
 console.log(`${city.name}/${mode.name}: 3 plans, final Java adoption ${plans.filter(p=>p.algorithmOptimization?.verified).length}, attempts=${plans.meta.javaDiagnostics.attempted}`);
}
console.log(`All-course matrix PASS: ${tested} modes, ${adopted} final Java-optimized recommendations across ${tested*3} cards`);
