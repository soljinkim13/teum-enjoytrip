import { mkdir, writeFile } from 'node:fs/promises';
import { dirname } from 'node:path';
import { mockPlaceProvider } from '../02-frontend/js/mocks/tourApi.mock.js';
import { EstimatedRouteProvider } from '../02-frontend/js/api/kakaoRoute.js';
import { generatePlans } from '../02-frontend/js/features/recommendation/generatePlans.js';
import { scorePlacePreference } from '../02-frontend/js/features/preferences/preferenceScoring.js';
const endpoint=process.env.TEUM_ALGORITHM_ENDPOINT || 'http://127.0.0.1:4173/api/algorithm/optimize';
const args=process.argv.slice(2);
const outfile=args[0]||'01-backend/target/qa/algorithm-benchmark.json';
const places=[
  {name:'서울',origin:{source:'manual',label:'서울시청',lat:37.5665,lng:126.9780}},
  {name:'광주',origin:{source:'manual',label:'광주 ACC',lat:35.1466,lng:126.9199}},
];
const cases=[];
for(const area of places) for(const hours of [2.5,5,8]) {
  const start=new Date('2026-10-02T10:00:00+09:00');
  const end=new Date(start.getTime()+hours*3600_000);
  const input={origin:area.origin,tripSpan:'day',startAt:start,endAt:end,
    transport:'transit',returnMode:'origin',accommodation:false,moods:['산책','문화']};
  const shared={input,placeProvider:mockPlaceProvider};
  const base=await generatePlans({...shared,routeProvider:new EstimatedRouteProvider(),
    config:{seed:42,javaOptimization:false}});
  const adjusted=await generatePlans({...shared,routeProvider:new EstimatedRouteProvider(),
    config:{seed:42,javaOptimizerFetch:fetch,javaOptimizerEndpoint:endpoint}});
  const toResult=(plans)=>plans.map(p=>({
    strategy:p.strategyId, places:p.places.length, travelMin:p.totalTravelMin,
    preferenceScore:Number(p.places.reduce((sum,x)=>sum+scorePlacePreference(x.place,null,{distanceM:0}),0).toFixed(4)),
    placeIds:p.places.map(x=>x.place.id), javaChosen:Boolean(p.algorithmOptimization),
    qualityDelta:p.algorithmOptimization ? Number((p.algorithmOptimization.finalScore-p.algorithmOptimization.baselineScore).toFixed(4)) : null,
    meetsDeadline:p.returnAt<=input.endAt,
  }));
  cases.push({area:area.name,hours,baseline:toResult(base),optimized:toResult(adjusted),javaAdopted:adjusted.filter(x=>x.algorithmOptimization).length});
}
const out={method:'62 TourAPI mock places, EstimatedRouteProvider. Java Beam/2-opt with real revalidation against estimated mocked provider, not live Kakao.',
  timestamp:'2026-10-15',cases};
await mkdir(dirname(outfile), { recursive: true });
await writeFile(outfile,JSON.stringify(out,null,2)+'\n');
console.log(`Recorded ${cases.length} experiments, ${cases.reduce((n,x)=>n+x.javaAdopted,0)} Java-adopted plans; ${outfile}`);
