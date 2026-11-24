import {mkdir,writeFile} from 'node:fs/promises';
import {dirname} from 'node:path';
import {generatePlans} from '../02-frontend/js/features/recommendation/generatePlans.js';
import {EstimatedRouteProvider} from '../02-frontend/js/api/kakaoRoute.js';
import {isMeal,isCore} from '../02-frontend/js/features/recommendation/mealPolicy.js';

const origin={source:'manual',label:'검증용 서울시청',lat:37.5665,lng:126.978};
const foods=Array.from({length:12},(_,i)=>({id:`food${i}`,type:'food',title:`테스트 음식점 ${i}`,contentTypeId:'39',
  lat:origin.lat+.0001+i*.00012,lng:origin.lng+.0001+i*.00012,openInfo:{status:'unknown'},categoryPath:'서울 · 음식'}));
const core=Array.from({length:10},(_,i)=>({id:`sight${i}`,type:'culture',title:`테스트 관광지 ${i}`,contentTypeId:'14',
  lat:origin.lat+.004+i*.00012,lng:origin.lng+.004+i*.00012,openInfo:{status:'unknown'},categoryPath:'서울 · 문화'}));
const provider={async getNearbyPlaces(){return [...foods,...core];},async getFoodCandidates(){return foods;}};
const input={origin,tripSpan:'day',startAt:new Date('2026-10-15T10:30:00+09:00'),endAt:new Date('2026-10-15T14:00:00+09:00'),
  transport:'transit',returnMode:'origin',accommodation:false,moods:['문화']};
const endpoint=process.env.TEUM_ALGORITHM_ENDPOINT||'http://127.0.0.1:8787/optimize';
const result=[];
for(const mode of ['java_off','java_on']) {
  const config={seed:42,...(mode==='java_on'?{javaOptimizerFetch:fetch,javaOptimizerEndpoint:endpoint}:{javaOptimization:false})};
  const plans=await generatePlans({input,placeProvider:provider,routeProvider:new EstimatedRouteProvider(),config});
  result.push({mode,discovered:plans.meta.discovered,shortlist:plans.meta.candidates,
    javaAdopted:plans.meta.javaOptimizedPlans,javaDiagnostics:plans.meta.javaDiagnostics,
    plans:plans.map((p)=>({strategy:p.strategyId,core:p.places.filter((x)=>isCore(x.place)).length,
      meals:p.places.filter((x)=>isMeal(x.place)).length,ids:p.places.map((x)=>x.place.id),
      travelMin:p.totalTravelMin,returnAt:p.returnAt.toISOString(),engine:p.algorithmDiagnostics?.status}))});
}
const data={dataset:'Synthetic 12 food and 10 tourist attractions, Seoul 10:30-14:00, EstimatedRouteProvider. Not live TourAPI/Kakao.',
  originalBaseline:{java_off:'3 / 3 plans were food-only; all three had three restaurants; original source reproduction /mnt/data/_teum_food_rootcause_repro.mjs'},result};
const path='01-backend/target/qa/food-balance.json';
await mkdir(dirname(path),{recursive:true});
await writeFile(path,JSON.stringify(data,null,2)+'\n');
console.log(`Food balance comparison saved to ${path}: ${JSON.stringify(result.map((r)=>({mode:r.mode,plans:r.plans.length,foodOnly:r.plans.filter((p)=>p.core===0).length,javaAdopted:r.javaAdopted})))}`);
