import { EstimatedRouteProvider } from '../../api/kakaoRoute.js';
import { minutesBetween } from './time.js';
import { scorePlacePreference } from '../preferences/preferenceScoring.js';
import { visitRole, isCore, isMeal } from './mealPolicy.js';

const DEFAULT_ENDPOINT = '/api/algorithm/optimize';
function moodBonus(place, moods = []) {
  let points = 0;
  for (const mood of moods) {
    if (mood === '산책' && ['attraction','course'].includes(place.type)) points += 4;
    if (mood === '카페' && place.type === 'food') points += 3;
    if (mood === '문화' && ['culture','event'].includes(place.type)) points += 4;
  }
  return points/8;
}
const estimated = new EstimatedRouteProvider();

/**
 * The only source of Beam Search / 2-opt results is the Java server.
 * Matrix uses estimated costs strictly for bounded search; generatePlans
 * independently revalidates each proposal using the actual route provider.
 */
export async function optimizeDayInJava({ ranked, input, effectivePreference, strategy, target, safetyBufferMin, minCount, mealCount, mealPolicy,
  fetchImpl = globalThis.fetch, endpoint = DEFAULT_ENDPOINT, timeoutMs = 1800, beamWidth = 20, destination = null }) {
  if (typeof fetchImpl !== 'function') throw new Error('Fetch unavailable');
  // Ranked candidates must retain food *and* core sightseeing opportunities.
  // The Java input budget stays capped to limit O(B*N*D) state expansion.
  const categories = [ranked.filter((x)=>isCore(x.place)),ranked.filter((x)=>isMeal(x.place)),
    ranked.filter((x)=>visitRole(x.place)==='cafe'),ranked];
  const candidates=[],seen=new Set();
  const guarantees=[Math.min(10,categories[0].length), Math.min(Math.max(2,mealPolicy.requiredMeals),categories[1].length),
    Math.min(1,categories[2].length),14];
  categories.forEach((group,i)=>{
    for(const item of group.slice(0,guarantees[i])){
      if(candidates.length>=14)break;
      if(!seen.has(item.place.id)){candidates.push(item);seen.add(item.place.id);}
    }
  });
  if (candidates.length < minCount) return [];
  // The final node may be lodging instead of the original departure point.
  const nodes = [input.origin, ...candidates.map((p) => p.place), destination || input.origin];
  const travelTimeMatrix = await Promise.all(nodes.map(async (from, i) => Promise.all(nodes.map(async (to, j) => {
    if (i === j) return 0;
    const route = await estimated.getRoute({ origin:from, destination:to, mode:input.transport });
    return route.durationMin;
  }))));
  const body = {
    availableMinutes:Math.round(minutesBetween(input.startAt,input.endAt)), safetyBufferMin,
    targetCount:Math.min(target,candidates.length), minCount,
    requiredFood:mealPolicy.requiredMeals, minCoreVisits:mealPolicy.minCore,
    maxMealVisits:mealPolicy.maxMeals, mealSlots:mealPolicy.slots,
    beamWidth, maxProposals:6, max2OptPasses:20,
    places:candidates.map((item)=>({
      id:String(item.place.id), type:visitRole(item.place),
      score:Number((scorePlacePreference(item.place,effectivePreference,{distanceM:item.distanceM})*0.76 + moodBonus(item.place,input.moods)*0.24).toFixed(6)),
      dwellMin:Math.max(1, Math.round(item.estimatedDwellMin)),
    })),
    travelTimeMatrix,
  };
  const controller = new AbortController();
  const timeout = setTimeout(()=>controller.abort(),timeoutMs);
  try {
    const response = await fetchImpl(endpoint,{ method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify(body),signal:controller.signal });
    if(!response.ok) throw new Error(`Java optimizer HTTP ${response.status}`);
    const data = await response.json();
    if(data.policyVersion!=='all-courses-v2') throw new Error('JAVA_ENGINE_VERSION_MISMATCH: restart npm run dev:java using the revised ZIP');
    if(data.algorithm!=='JAVA_BEAM_SEARCH_PLUS_2OPT' || !Array.isArray(data.proposals)) throw new Error('Invalid optimizer response');
    const byId=new Map(candidates.map((p)=>[String(p.place.id),p]));
    return data.proposals.map((proposal)=>{
      if(!Array.isArray(proposal.ids) || new Set(proposal.ids).size!==proposal.ids.length) return null;
      const items=proposal.ids.map((id)=>byId.get(String(id)));
      if(items.some((item)=>!item) || items.length<minCount || items.length>target) return null;
      const foodCount=items.filter((item)=>isMeal(item.place)).length;
      if(foodCount<body.requiredFood || foodCount>body.maxMealVisits || items.filter((item)=>isCore(item.place)).length<body.minCoreVisits) return null;
      return {selected:items, diagnostic:{ engine:'java', search:'Beam Search', routing:'2-opt',
        expandedStates:data.expandedStates, beamNanos:data.beamNanos, twoOptNanos:data.twoOptNanos,
        estimatedTravelMin:proposal.estimatedTravelMin, improvedByTwoOpt:proposal.improvedByTwoOpt }};
    }).filter(Boolean);
  } finally { clearTimeout(timeout); }
}
