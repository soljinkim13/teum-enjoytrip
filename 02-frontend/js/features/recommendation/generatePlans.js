import { validatePlannerInput } from '../planner/validation.js';
import { haversineMeters, hasValidCoordinates } from './distance.js';
import { addMinutes, minutesBetween } from './time.js';
import { CachedRouteProvider } from './routeCache.js';
import { DEFAULT_RECOMMENDATION_CONFIG } from './config.js';
import { optimizeDayInJava } from './javaOptimizer.js';
import { buildMealPolicy, isCore, isMeal, visitRole, validatePlanComposition } from './mealPolicy.js';
import { selectBalancedCandidates } from './candidateSelector.js';
import { scorePlacePreference } from '../preferences/preferenceScoring.js';
import { buildPersonalizedStrategies, preferenceForStrategy, personalizedTargetCount, strategyDwellScale, strategySafetyBuffer, strategyTitle } from './personalizedStrategies.js';

const TYPE_DWELL = { attraction:60, culture:55, event:55, course:65, shopping:45, food:50, lodging:20, unknown:45 };
function uniqById(items) {
  const seen = new Set();
  return items.filter((item) => {
    const id = item?.id || item?.place?.id;
    if (!id || seen.has(id)) return false;
    seen.add(id); return true;
  });
}

function plannerMoodScore(place, moods) {
  let score = 0;
  for (const mood of moods || []) {
    if (mood === '산책' && ['attraction','course'].includes(place.type)) score += 4;
    if (mood === '카페' && place.type === 'food') score += 3;
    if (mood === '문화' && ['culture','event'].includes(place.type)) score += 4;
  }
  return score;
}

function createRng(seed) {
  let a = Number(seed) || 1;
  return () => { a |= 0; a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
}

function shuffle(items, rng) {
  const result = [...items];
  for (let i = result.length - 1; i > 0; i -= 1) { const j = Math.floor(rng() * (i + 1)); [result[i], result[j]] = [result[j], result[i]]; }
  return result;
}

async function mapLimit(items, limit, mapper) {
  const results = new Array(items.length); let cursor = 0;
  async function worker() {
    while (cursor < items.length) {
      const index = cursor; cursor += 1;
      try { results[index] = { status:'fulfilled', value:await mapper(items[index], index) }; }
      catch (reason) { results[index] = { status:'rejected', reason }; }
    }
  }
  await Promise.all(Array.from({ length:Math.min(limit, items.length) }, () => worker()));
  return results;
}

function selectBaseCandidates(routed, input, effectivePreference = null) {
  return [...routed].sort((a, b) => {
    const prefA = scorePlacePreference(a.place, effectivePreference, { distanceM:a.distanceM });
    const prefB = scorePlacePreference(b.place, effectivePreference, { distanceM:b.distanceM });
    const moodA = plannerMoodScore(a.place, input.moods) / 8;
    const moodB = plannerMoodScore(b.place, input.moods) / 8;
    const combinedA = prefA * 0.76 + moodA * 0.24;
    const combinedB = prefB * 0.76 + moodB * 0.24;
    if (Math.abs(combinedB - combinedA) > 0.01) return combinedB - combinedA;
    const openA = a.place.openInfo?.status === 'confirmed_open' ? 0 : 1;
    const openB = b.place.openInfo?.status === 'confirmed_open' ? 0 : 1;
    if (openA !== openB) return openA - openB;
    return a.distanceM - b.distanceM;
  });
}

// Compare proposals only after the existing real-route validator has accepted them.
// This guards against optimistic distance-only matrices and preserves final hard gates.
function scoreVerifiedDayPlan(plan, preference, origin, moods) {
  if (!plan) return -Infinity;
  const sum = plan.places.reduce((total,entry)=>total+
    (scorePlacePreference(entry.place,preference,{distanceM:haversineMeters(origin,entry.place)})*0.76+
      plannerMoodScore(entry.place,moods)/8*0.24),0);
  return 100*sum-0.4*plan.totalTravelMin;
}

function personalizationReason(effectivePreference, input, strategy) {
  if (!strategy) return null;
  if (effectivePreference?.source === 'neutral') {
    const override = (input.moods || []).length ? `이번 여행의 ${(input.moods || []).join(' · ')} 분위기` : '이번 여행 조건';
    return `${override}을 기준으로 ${strategy.tagline}`;
  }
  return strategy.tagline;
}

function dwellMinutes(place, effectivePreference, strategy, { micro = false, overnight = false } = {}) {
  const base = TYPE_DWELL[place.type] || 45;
  const scale = strategyDwellScale(effectivePreference, strategy, { micro, overnight });
  return Math.max(micro ? 30 : 35, Math.round(base * scale));
}

function routeHasEstimate(route) { return route?.providerStatus === 'estimated'; }
function addRouteCost(acc, route) {
  acc.travel += route.durationMin || 0;
  if (Number.isFinite(route.fare)) { acc.cost += route.fare; acc.hasFare = true; }
  if (route?.mode === 'walk' && route?.requestedMode === 'transit') acc.walking = true;
  if (routeHasEstimate(route)) { acc.estimated = true; if (route.fallbackReason) acc.fallback = true; }
}
function appendEstimateWarning(warnings, metrics) {
  if (metrics.walking) warnings.push('가까운 일부 구간은 대중교통 경로 대신 Kakao 도보 경로를 사용했습니다.');
  if (!metrics.estimated) return;
  warnings.push(metrics.fallback
    ? '일부 경로는 Kakao 경로 응답 실패로 거리 기반 예상값을 사용했습니다.'
    : '일부 이동시간/요금은 거리 기반 예상값입니다.');
}

async function buildDayPlan({ type, strategy, effectivePreference, title, theme = null, selected, input, routeProvider, safetyBufferMin, lodging = null, lodgingOptions = [],mealPolicy=null }) {
  if (!selected.length) return null;
  const consumedMealSlots=new Set();
  const places = [], warnings = [], metrics = { travel:0, cost:0, hasFare:false, estimated:false, fallback:false, walking:false };
  let cursor = new Date(input.startAt), current = input.origin;
  const micro = minutesBetween(input.startAt, input.endAt) < 180;

  for (const item of selected) {
    const place = item.place || item;
    const route = await routeProvider.getRoute({ origin:current, destination:place, mode:input.transport });
    if (!route || route.providerStatus === 'unavailable' || !route.durationMin) return null;
    addRouteCost(metrics, route);
    cursor = addMinutes(cursor, route.durationMin);
    const dwellMin = dwellMinutes(place, effectivePreference, strategy, { micro });
    if(isMeal(place) && mealPolicy?.slots?.length) {
      const fromStart=minutesBetween(input.startAt,cursor);
      const slot=mealPolicy.slots.find((s)=>!consumedMealSlots.has(s.id)
        && Math.max(fromStart,s.fromMin)+dwellMin<=s.toMin);
      if(!slot) return null;
      const wait=Math.max(0,slot.fromMin-fromStart);
      if(wait>100) return null; // avoid a meal recommendation with excessive idle time
      if(wait>0){cursor=addMinutes(cursor,wait);warnings.push(`식사 시간에 맞춰 ${wait}분 여유를 두었습니다.`);}
      consumedMealSlots.add(slot.id);
    }
    const arriveAt = new Date(cursor); cursor = addMinutes(cursor, dwellMin); const leaveAt = new Date(cursor);
    if (place.openInfo?.status === 'unknown') warnings.push(`${place.title}: 운영시간 확인 필요`);
    places.push({ place, day:1, arriveAt, leaveAt, dwellMin, travelFromPrevious:route });
    current = place;
  }

  let returnRoute = null, lodgingRoute = null, lodgingArrivalAt = null;
  if (input.accommodation && lodging) {
    lodgingRoute = await routeProvider.getRoute({ origin:current, destination:lodging, mode:input.transport });
    if (!lodgingRoute || lodgingRoute.providerStatus === 'unavailable' || !lodgingRoute.durationMin) return null;
    addRouteCost(metrics, lodgingRoute); cursor = addMinutes(cursor, lodgingRoute.durationMin); lodgingArrivalAt = new Date(cursor);
  } else {
    returnRoute = await routeProvider.getRoute({ origin:current, destination:input.origin, mode:input.transport });
    if (!returnRoute || returnRoute.providerStatus === 'unavailable' || !returnRoute.durationMin) return null;
    addRouteCost(metrics, returnRoute); cursor = addMinutes(cursor, returnRoute.durationMin);
  }

  const hardDeadline = addMinutes(input.endAt, -safetyBufferMin);
  if (cursor > hardDeadline) return null;
  appendEstimateWarning(warnings, metrics);
  return {
    id:`${type}_${Date.now()}_${Math.random().toString(36).slice(2,7)}`, type, strategyId:strategy?.id || type, strategyLabel:strategy?.label || null, strategyIcon:strategy?.icon || null, strategyTag:strategy?.tag || null, strategyTagline:strategy?.tagline || null, strategy, theme, title, tripSpan:'day', dayCount:1,
    areaLabel:selected[0]?.place?.categoryPath?.split(' · ')[0] || selected[0]?.place?.address?.split(' ').slice(0,2).join(' ') || '가까운 여행',
    startAt:new Date(input.startAt), returnAt:new Date(cursor), totalDurationMin:minutesBetween(input.startAt, cursor), activeDurationMin:places.reduce((s,p)=>s+p.dwellMin,0)+metrics.travel,
    transportCost:metrics.hasFare && input.transport === 'transit' ? metrics.cost : null, totalTravelMin:metrics.travel, places,
    lodging:input.accommodation ? lodging : null, lodgingOptions:input.accommodation ? lodgingOptions : [], warnings:[...new Set(warnings)], returnRoute, lodgingRoute, lodgingArrivalAt, safetyBufferMin,
  };
}

// Construct Korean local dates explicitly. Node in CI frequently runs in UTC;
// Date#setHours would otherwise turn "09:30" into 18:30 KST.
function atSeoulClock(reference,hour,minute=0) {
  const parts=Object.fromEntries(new Intl.DateTimeFormat('en-GB',{
    timeZone:'Asia/Seoul',year:'numeric',month:'2-digit',day:'2-digit',
  }).formatToParts(new Date(reference)).map((part)=>[part.type,part.value]));
  return new Date(`${parts.year}-${parts.month}-${parts.day}T${String(hour).padStart(2,'0')}:${String(minute).padStart(2,'0')}:00+09:00`);
}
function overnightDay1Deadline(input) {return atSeoulClock(input.startAt,22,30);}
function overnightDay2Start(input) {
  const start = atSeoulClock(input.endAt,9,30);
  if (minutesBetween(start, input.endAt) < 150) return addMinutes(input.endAt, -180);
  return start;
}

function overnightSplitIndex(length, input) {
  if (length < 2) return 1;
  const day1Deadline = overnightDay1Deadline(input);
  const day2Start = overnightDay2Start(input);
  const day1Capacity = Math.max(60, minutesBetween(input.startAt, day1Deadline));
  const day2Capacity = Math.max(60, minutesBetween(day2Start, input.endAt));
  const share = day1Capacity / (day1Capacity + day2Capacity);
  return Math.max(1, Math.min(length - 1, Math.round(length * share)));
}

function splitOvernight(selected, input) {
  if (selected.length < 2) return { day1:[], day2:[] };
  const cut = overnightSplitIndex(selected.length, input);
  return { day1:selected.slice(0, cut), day2:selected.slice(cut) };
}

async function buildOvernightPlan({ type, strategy, effectivePreference, title, theme = null, selected, input, routeProvider, safetyBufferMin, lodging, lodgingOptions = [] }) {
  if (!lodging || selected.length < 2) return null;
  const { day1, day2 } = splitOvernight(selected, input);
  if (!day1.length || !day2.length) return null;
  const places = [], warnings = [], metrics = { travel:0, cost:0, hasFare:false, estimated:false, fallback:false, walking:false };
  let cursor = new Date(input.startAt), current = input.origin;
  const day1Deadline = overnightDay1Deadline(input);

  // Each overnight meal must fall inside a Korean-local lunch/dinner window.
  // Unknown opening hours remain a warning; these windows are meal-planning
  // constraints, not claims about the restaurant's actual opening hours.
  const usedMealWindows = new Set();
  function arrangeOvernightMeal(place,day) {
    if(!isMeal(place)) return true;
    const dayRef=day===1?input.startAt:input.endAt;
    const dwellMin=dwellMinutes(place,effectivePreference,strategy,{overnight:true});
    for(const [label,startHour,startMinute,endHour,endMinute] of [
      ['lunch',11,30,14,30],['dinner',17,30,20,30],
    ]) {
      const id=`${day}-${label}`;
      if(usedMealWindows.has(id))continue;
      const begin=atSeoulClock(dayRef,startHour,startMinute);
      const end=atSeoulClock(dayRef,endHour,endMinute);
      const proposed=new Date(Math.max(cursor.getTime(),begin.getTime()));
      const wait=minutesBetween(cursor,proposed);
      if(wait>100||addMinutes(proposed,dwellMin)>end)continue;
      if(wait>0) {cursor=proposed;warnings.push(`식사 시간에 맞춰 ${Math.round(wait)}분 여유를 두었습니다.`);}
      usedMealWindows.add(id);return true;
    }
    return false;
  }

  for (const item of day1) {
    const place = item.place || item;
    if(place.type==='food' && places.length && places.at(-1).place.type==='food') return null;
    const route = await routeProvider.getRoute({ origin:current, destination:place, mode:input.transport });
    if (!route || route.providerStatus === 'unavailable' || !route.durationMin) return null;
    addRouteCost(metrics, route); cursor = addMinutes(cursor, route.durationMin);
    if(!arrangeOvernightMeal(place,1)) return null;
    const dwellMin = dwellMinutes(place, effectivePreference, strategy, { overnight:true });
    const arriveAt = new Date(cursor); cursor = addMinutes(cursor, dwellMin); const leaveAt = new Date(cursor);
    if (place.openInfo?.status === 'unknown') warnings.push(`${place.title}: 운영시간 확인 필요`);
    places.push({ place, day:1, arriveAt, leaveAt, dwellMin, travelFromPrevious:route }); current = place;
  }

  const lodgingRoute = await routeProvider.getRoute({ origin:current, destination:lodging, mode:input.transport });
  if (!lodgingRoute || lodgingRoute.providerStatus === 'unavailable' || !lodgingRoute.durationMin) return null;
  addRouteCost(metrics, lodgingRoute); cursor = addMinutes(cursor, lodgingRoute.durationMin);
  const lodgingArrivalAt = new Date(cursor);
  if (lodgingArrivalAt > day1Deadline) return null;

  const day2StartAt = overnightDay2Start(input);
  cursor = new Date(day2StartAt); current = lodging;
  for (const item of day2) {
    const place = item.place || item;
    if(place.type==='food' && places.at(-1)?.day===2 && places.at(-1).place.type==='food') return null;
    const route = await routeProvider.getRoute({ origin:current, destination:place, mode:input.transport });
    if (!route || route.providerStatus === 'unavailable' || !route.durationMin) return null;
    addRouteCost(metrics, route); cursor = addMinutes(cursor, route.durationMin);
    if(!arrangeOvernightMeal(place,2)) return null;
    const dwellMin = dwellMinutes(place, effectivePreference, strategy, { overnight:true });
    const arriveAt = new Date(cursor); cursor = addMinutes(cursor, dwellMin); const leaveAt = new Date(cursor);
    if (place.openInfo?.status === 'unknown') warnings.push(`${place.title}: 운영시간 확인 필요`);
    places.push({ place, day:2, arriveAt, leaveAt, dwellMin, travelFromPrevious:route }); current = place;
  }

  const returnRoute = await routeProvider.getRoute({ origin:current, destination:input.origin, mode:input.transport });
  if (!returnRoute || returnRoute.providerStatus === 'unavailable' || !returnRoute.durationMin) return null;
  addRouteCost(metrics, returnRoute); cursor = addMinutes(cursor, returnRoute.durationMin);
  if (cursor > addMinutes(input.endAt, -safetyBufferMin)) return null;
  appendEstimateWarning(warnings, metrics);
  return {
    id:`${type}_${Date.now()}_${Math.random().toString(36).slice(2,7)}`, type, strategyId:strategy?.id || type, strategyLabel:strategy?.label || null, strategyIcon:strategy?.icon || null, strategyTag:strategy?.tag || null, strategyTagline:strategy?.tagline || null, strategy, theme, title, tripSpan:'overnight', dayCount:2,
    areaLabel:selected[0]?.place?.categoryPath?.split(' · ')[0] || '가까운 여행', startAt:new Date(input.startAt), returnAt:new Date(cursor),
    totalDurationMin:minutesBetween(input.startAt, cursor), activeDurationMin:places.reduce((s,p)=>s+p.dwellMin,0)+metrics.travel,
    transportCost:metrics.hasFare && input.transport === 'transit' ? metrics.cost : null, totalTravelMin:metrics.travel, places, lodging, lodgingOptions,
    warnings:[...new Set(warnings)], returnRoute, lodgingRoute, lodgingArrivalAt, day2StartAt, day1EndAt:lodgingArrivalAt, safetyBufferMin,
  };
}

async function buildWithValidatedLodgings(options, selected, title) {
  const candidates = options.lodgingCandidates || [];
  const variants = [];
  for (const lodging of candidates) {
    const plan = options.input.tripSpan === 'overnight'
      ? await buildOvernightPlan({ ...options, selected, title, lodging, lodgingOptions:[] })
      : await buildDayPlan({ ...options, selected, title, lodging, lodgingOptions:[] });
    if (!plan) continue;
    variants.push(plan);
    if (variants.length >= 5) break;
  }
  if (!variants.length) return null;

  const lodgingOptions = variants.map((variant) => variant.lodging);
  const snapshots = variants.map((variant) => ({
    ...variant,
    lodgingOptions,
    lodgingVariants:undefined,
  }));
  return {
    ...snapshots[0],
    lodgingOptions,
    lodgingVariants:snapshots,
  };
}

// Day meal placement is a scheduling decision: test a bounded number of food
// positions against the *actual* routed timeline, not just food counts.
function dayMealOrders(selected) {
  const meals=selected.filter((item)=>isMeal(item.place));
  if(!meals.length) return [selected];
  const others=selected.filter((item)=>!isMeal(item.place));
  const orders=[];
  const insert=(cursor,mealIndex,remaining)=>{
    if(mealIndex===meals.length) {orders.push([...cursor,...remaining]);return;}
    for(let index=0;index<=remaining.length;index++) {
      insert([...cursor,...remaining.slice(0,index),meals[mealIndex]],mealIndex+1,remaining.slice(index));
      // Two meal case only: the second meal must remain after the first one.
    }
  };
  insert([],0,others);
  // Keep original order before alternatives and bound network route validation.
  const key=(items)=>items.map((x)=>x.place.id).join('|');
  const uniq=new Map();
  for(const order of [selected,...orders]) if(!uniq.has(key(order))) uniq.set(key(order),order);
  return [...uniq.values()].slice(0,18);
}

async function tryBuildWithTrim(options, minCount) {
  let selected = [...options.selected];
  let bestPlan = null;
  const policy=options.mealPolicy;
  const lodgingTarget = Math.min(5, options.lodgingCandidates?.length || 0);
  while(selected.length>=minCount) {
    const orders=options.input.tripSpan==='day' ? dayMealOrders(selected) : [selected];
    for(const sequence of orders) {
      const title=strategyTitle(options.strategy,sequence,options.input.tripSpan);
      const plan=options.input.accommodation
        ? await buildWithValidatedLodgings(options,sequence,title)
        : await buildDayPlan({...options,selected:sequence,title,lodging:null,lodgingOptions:[]});
      if(!plan || !validatePlanComposition(plan,policy).ok) continue;
      if(!options.input.accommodation) return plan;
      if(!bestPlan || (plan.lodgingOptions?.length||0)>(bestPlan.lodgingOptions?.length||0)) bestPlan=plan;
      if((plan.lodgingOptions?.length||0)>=lodgingTarget) return plan;
    }
    if(selected.length===minCount) break;
    // Never lose a necessary meal or the last tourist attraction during trimming.
    const optionalFood=selected.findLastIndex((item)=>isMeal(item.place)) >= 0
      && selected.filter((item)=>isMeal(item.place)).length>policy.requiredMeals;
    let removal=optionalFood ? selected.findLastIndex((item)=>isMeal(item.place))
      : selected.findLastIndex((item)=>!isMeal(item.place) && selected.filter((p)=>isCore(p.place)).length > policy.minCore);
    if(removal<0) break;
    selected.splice(removal,1);
  }
  return bestPlan;
}


// A strategy can fail its first route even when a different, valid set of places
// exists. Search a bounded number of *distinct* combinations before dropping a
// recommendation card. Never manufacture duplicate or infeasible itineraries.
async function recoverDayCourse({ buildOptions, ranked, target, minCount, priorPlans, allowReducedBuffer = true }) {
  if (buildOptions.input.tripSpan !== 'day' || buildOptions.input.accommodation) return null;
  const policy = buildOptions.mealPolicy;
  const cores = uniqById(ranked.filter((item) => isCore(item.place)));
  const meals = uniqById(ranked.filter((item) => isMeal(item.place)));
  const optional = uniqById(ranked.filter((item) => !isCore(item.place) && !isMeal(item.place)));
  if (cores.length < policy.minCore || meals.length < policy.requiredMeals) return null;
  const minSize = Math.max(minCount, policy.minCore + policy.requiredMeals);
  const sizes = [...new Set([target, target - 1, target - 2, minSize])]
    .map((n) => Math.min(n, ranked.length)).filter((n) => n >= minSize);
  const buffers = [buildOptions.safetyBufferMin];
  if (allowReducedBuffer && buildOptions.safetyBufferMin > 8) buffers.push(8);
  const isDuplicate = (plan) => priorPlans.some((other) => overlapRatio(plan, other) > 0.82);

  // The original order is already tried; cover different tourist/restaurant
  // anchors, rather than selecting the same top-scored pair each time.
  for (const safetyBufferMin of buffers) {
    for (const size of sizes) {
      for (let coreOffset = 0; coreOffset < Math.min(cores.length, 7); coreOffset++) {
        for (let mealOffset = 0; mealOffset < Math.max(1, Math.min(meals.length, 3)); mealOffset++) {
          const rotatedCore = [...cores.slice(coreOffset), ...cores.slice(0, coreOffset)];
          const rotatedMeals = [...meals.slice(mealOffset), ...meals.slice(0, mealOffset)];
          const selected = [];
          const ids = new Set();
          const add = (item) => { if (item && !ids.has(item.place.id) && selected.length < size) { selected.push(item); ids.add(item.place.id); } };
          rotatedCore.slice(0, policy.minCore).forEach(add);
          rotatedMeals.slice(0, policy.requiredMeals).forEach(add);
          for (const item of (policy.requiredMeals === 0
            ? [...optional, ...rotatedCore.slice(policy.minCore)]
            : [...rotatedCore.slice(policy.minCore), ...optional])) add(item);
          if (selected.length < minSize) continue;
          const plan = await tryBuildWithTrim({ ...buildOptions, selected, safetyBufferMin }, minCount);
          if (!plan || isDuplicate(plan)) continue;
          if (safetyBufferMin < buildOptions.safetyBufferMin) {
            plan.warnings = [...new Set([...(plan.warnings || []),
              `일정 성립을 위해 귀가 여유시간을 ${buildOptions.safetyBufferMin}분에서 ${safetyBufferMin}분으로 조정했습니다.`])];
            plan.courseRecovery = { reducedSafetyBuffer:true, originalSafetyBufferMin:buildOptions.safetyBufferMin };
          } else plan.courseRecovery = { alternativePlaces:true };
          return plan;
        }
      }
    }
  }
  return null;
}

// Lodging-enabled alternatives must respect the same hotel/day validators.
// This is only a bounded recovery path when one of the three strategies fails
// or duplicates another; it never creates a fabricated/infeasible itinerary.
async function recoverLodgingCourse({buildOptions,ranked,target,minCount,priorPlans}) {
  if (!buildOptions.input.accommodation) return null;
  const policy=buildOptions.mealPolicy;
  const core=uniqById(ranked.filter((item)=>isCore(item.place)));
  const meals=uniqById(ranked.filter((item)=>isMeal(item.place)));
  if(core.length<policy.minCore || meals.length<policy.requiredMeals)return null;
  for(let coreOffset=0;coreOffset<Math.min(6,core.length);coreOffset++) {
    for(let mealOffset=0;mealOffset<Math.max(1,Math.min(3,meals.length));mealOffset++) {
      const rotatedCore=[...core.slice(coreOffset),...core.slice(0,coreOffset)];
      const rotatedMeals=[...meals.slice(mealOffset),...meals.slice(0,mealOffset)];
      const ordered=uniqById([...rotatedCore.slice(0,Math.max(policy.minCore,2)),
        ...rotatedMeals.slice(0,policy.requiredMeals),...rotatedCore.slice(2),
        ...ranked.filter((item)=>!isCore(item.place)&&!isMeal(item.place))]).slice(0,target);
      const selected=buildOptions.input.tripSpan==='overnight'
        ? arrangeOvernightMeals(ordered,uniqById([...rotatedCore,...rotatedMeals,...ranked]),buildOptions.input,policy.requiredMeals)
        : composeDaySelection(ordered,uniqById([...rotatedCore,...rotatedMeals,...ranked]),policy,target);
      if(selected.length<minCount)continue;
      const plan=await tryBuildWithTrim({...buildOptions,selected},minCount);
      if(plan && !priorPlans.some((other)=>overlapRatio(plan,other)>0.82)) {
        plan.courseRecovery={alternativePlaces:true,lodgingAware:true};
        return plan;
      }
    }
  }
  return null;
}

function composeDaySelection(selected,pool,policy,target) {
  const nonMeals=uniqById([...selected,...pool].filter((item)=>!isMeal(item.place)));
  const mealItems=uniqById([...selected,...pool].filter((item)=>isMeal(item.place)));
  const core=[...nonMeals].filter((item)=>isCore(item.place));
  const ordered=[];const used=new Set();
  const add=(item)=>{if(item && !used.has(item.place.id) && ordered.length<target){ordered.push(item);used.add(item.place.id);}};
  for(const item of core.slice(0,policy.minCore)) add(item);
  for(const item of mealItems.slice(0,policy.requiredMeals)) add(item);
  for(const item of nonMeals) add(item);
  return ordered;
}

function arrangeOvernightMeals(selected, pool, input, count = 2) {
  const targetLength = Math.max(4, selected.length);
  const merged = uniqById([...selected, ...pool]);
  const foods = merged.filter((item) => isMeal(item.place)).slice(0, count);
  const usedFood = new Set(foods.map((item) => item.place.id));
  const nonFoods = uniqById([
    ...selected.filter((item) => !isMeal(item.place)),
    ...pool.filter((item) => !isMeal(item.place) && !usedFood.has(item.place.id)),
  ]).slice(0, Math.max(0, targetLength - foods.length));
  const finalLength = nonFoods.length + foods.length;
  if (!foods.length || finalLength < 2) return [...nonFoods, ...foods];

  const cut = overnightSplitIndex(finalLength, input);
  const slots = new Array(finalLength).fill(null);
  const mealSlots = foods.length === 1
    ? [Math.max(0, cut - 1)]
    : [Math.max(0, cut - 1), Math.min(finalLength - 1, cut + Math.max(0, Math.floor((finalLength - cut - 1) / 2)))];
  foods.forEach((food, index) => {
    let slot = mealSlots[index] ?? finalLength - 1;
    while (slots[slot] && slot < finalLength - 1) slot += 1;
    while (slots[slot] && slot > 0) slot -= 1;
    slots[slot] = food;
  });
  let cursor = 0;
  for (let i = 0; i < slots.length; i += 1) {
    if (slots[i]) continue;
    slots[i] = nonFoods[cursor++] || null;
  }
  return slots.filter(Boolean);
}

function overlapRatio(a, b) {
  if (!a?.places?.length || !b?.places?.length) return 0;
  const aa = new Set(a.places.map((p) => p.place.id)), bb = new Set(b.places.map((p) => p.place.id));
  let common = 0; aa.forEach((id) => { if (bb.has(id)) common += 1; });
  return common / Math.max(aa.size, bb.size);
}

function routeDiagnostic(from, to, route, kind) {
  if (!route) return null;
  return {
    from:from?.title || from?.label || '출발지',
    to:to?.title || to?.label || '도착지',
    kind,
    mode:route.mode,
    requestedMode:route.requestedMode || route.mode,
    durationMin:route.durationMin || 0,
    distanceM:Number.isFinite(route.distanceM) ? route.distanceM : null,
    providerStatus:route.providerStatus || 'unknown',
    reason:route.fallbackReason || route.failureReason || null,
    walkFallbackReason:route.walkFallbackReason || null,
  };
}

function buildRouteDiagnostics(plan, input) {
  const diagnostics = [];
  const day1 = plan.places.filter((entry) => entry.day !== 2);
  const day2 = plan.places.filter((entry) => entry.day === 2);
  let current = input.origin;
  for (const entry of day1) {
    diagnostics.push(routeDiagnostic(current, entry.place, entry.travelFromPrevious, 'visit'));
    current = entry.place;
  }
  if (plan.lodging && plan.lodgingRoute) {
    diagnostics.push(routeDiagnostic(current, plan.lodging, plan.lodgingRoute, 'lodging'));
    current = plan.lodging;
  }
  for (const entry of day2) {
    diagnostics.push(routeDiagnostic(current, entry.place, entry.travelFromPrevious, 'visit'));
    current = entry.place;
  }
  if (plan.returnRoute) diagnostics.push(routeDiagnostic(current, input.origin, plan.returnRoute, 'return'));
  return diagnostics.filter(Boolean);
}

function withMeta(plans, meta) { plans.meta = meta; return plans; }

/**
 * Run the SAME Java Beam Search + 2-opt engine against every supported itinerary.
 * A lodging day terminates at the chosen hotel, not back at the departure point.
 * Overnight schedules use two bounded Java searches separated by the fixed hotel
 * stop; candidates are always rechecked with the real route provider afterwards.
 * This deliberately does not claim a globally optimal joint hotel/day assignment.
 */
async function optimizeLodgingCourseInJava({plan, buildOptions, ranked, strategyPreference, target,
  safetyBufferMin, config, minCount}) {
  if (!plan?.lodging) return [];
  const input=buildOptions.input;
  const common={
    effectivePreference:strategyPreference,strategy:buildOptions.strategy,
    fetchImpl:config.javaOptimizerFetch || globalThis.fetch,
    endpoint:config.javaOptimizerEndpoint || '/api/algorithm/optimize',
    timeoutMs:config.javaTimeoutMs || 1800,beamWidth:config.beamWidth || 20,
  };
  if (input.tripSpan === 'day') {
    return (await optimizeDayInJava({
      ...common, ranked:ranked.map((item)=>({...item,estimatedDwellMin:dwellMinutes(
        item.place,buildOptions.effectivePreference,buildOptions.strategy,
        {micro:minutesBetween(input.startAt,input.endAt)<180})})),
      input, destination:plan.lodging, target, safetyBufferMin,minCount,
      mealCount:buildOptions.mealPolicy.requiredMeals,mealPolicy:buildOptions.mealPolicy,
    })).map((candidate)=>({...candidate, diagnostic:{...candidate.diagnostic, segment:'day-to-lodging'}}));
  }
  // Preserve the original day split so the legacy timeline/check-in validator
  // will validate exactly the same first/second-day boundaries as our search.
  const lookup=new Map(ranked.map((item)=>[String(item.place.id),item]));
  const first=plan.places.filter((entry)=>entry.day===1).map((entry)=>lookup.get(String(entry.place.id))).filter(Boolean);
  const second=plan.places.filter((entry)=>entry.day===2).map((entry)=>lookup.get(String(entry.place.id))).filter(Boolean);
  if (!first.length || !second.length || first.length+second.length!==plan.places.length) return [];
  const firstIds=new Set(first.map((item)=>item.place.id));
  const secondIds=new Set(second.map((item)=>item.place.id));
  // Include extra options for each day, but never steal a place from the other
  // day's currently valid schedule. This makes replacement possible without
  // introducing duplicate attractions between days.
  const dayPool=(fixed,forbidden)=>uniqById([
    ...fixed,...ranked.filter((item)=>!forbidden.has(item.place.id)),
  ]).slice(0,12).map((item)=>({...item,estimatedDwellMin:dwellMinutes(
    item.place,buildOptions.effectivePreference,buildOptions.strategy,{overnight:true})}));
  const segmentPolicy=(fixed)=>{
    const food=fixed.filter((item)=>isMeal(item.place)).length;
    const core=fixed.filter((item)=>isCore(item.place)).length;
    return {requiredMeals:food,maxMeals:food,minCore:Math.min(1,core),slots:[]};
  };
  const day1Deadline=overnightDay1Deadline(input);
  const day2Start=overnightDay2Start(input);
  const firstInput={...input,tripSpan:'day',accommodation:false,
    origin:input.origin,startAt:input.startAt,endAt:day1Deadline};
  const secondInput={...input,tripSpan:'day',accommodation:false,
    origin:plan.lodging,startAt:day2Start,endAt:input.endAt};
  if (minutesBetween(firstInput.startAt,firstInput.endAt)<120 ||
      minutesBetween(secondInput.startAt,secondInput.endAt)<120) return [];
  const firstProposals=await optimizeDayInJava({...common,
    ranked:dayPool(first,secondIds), input:firstInput,destination:plan.lodging,
    target:first.length,minCount:first.length,safetyBufferMin:0,
    mealCount:first.filter((item)=>isMeal(item.place)).length,mealPolicy:segmentPolicy(first)});
  if (!firstProposals.length) return [];
  const secondProposals=await optimizeDayInJava({...common,
    ranked:dayPool(second,firstIds), input:secondInput,destination:input.origin,
    target:second.length,minCount:second.length,safetyBufferMin,
    mealCount:second.filter((item)=>isMeal(item.place)).length,mealPolicy:segmentPolicy(second)});
  const candidates=[];
  for (const day1 of firstProposals.slice(0,3)) for (const day2 of secondProposals.slice(0,3)) {
    const selected=[...day1.selected,...day2.selected];
    if(new Set(selected.map((item)=>item.place.id)).size!==selected.length) continue;
    // Check actual routed travel, overnight boundary, lodging reachability and
    // the shared meal/core composition constraints; estimated Java cost alone
    // must never authorize a user-facing itinerary.
    const candidate=await buildOvernightPlan({...buildOptions,
      selected, lodging:plan.lodging,lodgingOptions:plan.lodgingOptions||[],
      title:strategyTitle(buildOptions.strategy,selected,'overnight')});
    if (!candidate || !validatePlanComposition(candidate,buildOptions.mealPolicy).ok)continue;
    candidates.push({selected,verified:candidate, diagnostic:{engine:'java',search:'Beam Search',routing:'2-opt',
      segment:'overnight-day1+day2',verified:true,
      expandedStates:(day1.diagnostic.expandedStates||0)+(day2.diagnostic.expandedStates||0),
      improvedByTwoOpt:Boolean(day1.diagnostic.improvedByTwoOpt||day2.diagnostic.improvedByTwoOpt)}});
  }
  return candidates;
}

export async function generatePlans({ input:rawInput, placeProvider, routeProvider, config = {}, effectivePreference = null }) {
  const { valid, errors, input } = validatePlannerInput(rawInput);
  if (!valid) { const error = new Error(errors.join(' ')); error.code = 'INVALID_PLANNER_INPUT'; error.details = errors; throw error; }
  if (!placeProvider?.getNearbyPlaces || !routeProvider?.getRoute) throw new Error('Provider contract is incomplete.');

  const cfg = { ...DEFAULT_RECOMMENDATION_CONFIG, ...config };
  const cachedRoutes = routeProvider instanceof CachedRouteProvider ? routeProvider : new CachedRouteProvider(routeProvider);
  const preliminaryPolicy=buildMealPolicy(input,[]);
  const requestedMealCount=input.tripSpan==='overnight'?2:preliminaryPolicy.slots.length;
  const nearbyParams = { lat:input.origin.lat, lng:input.origin.lng, radius:cfg.candidateRadiusM, page:1 };
  const [generalPlaces, foodPlaces] = await Promise.all([
    placeProvider.getNearbyPlaces({ ...nearbyParams, size:input.tripSpan === 'overnight' ? Math.max(48,cfg.initialCandidateLimit) : cfg.initialCandidateLimit }),
    requestedMealCount > 0 && placeProvider.getFoodCandidates
      ? placeProvider.getFoodCandidates({ ...nearbyParams, size:12 })
      : Promise.resolve([]),
  ]);
  const discovered = uniqById([...(generalPlaces || []), ...(foodPlaces || [])]);
  const mealPolicy=buildMealPolicy(input,discovered);
  const shortlistLimit = input.tripSpan === 'overnight' ? Math.max(14, cfg.routeShortlistLimit) : Math.max(10, cfg.routeShortlistLimit);
  const rawCandidates = uniqById((discovered || [])
    .filter(hasValidCoordinates).filter((place) => place.openInfo?.status !== 'confirmed_closed').filter((place) => place.type !== 'lodging')
    .map((place) => ({ place, distanceM:haversineMeters(input.origin, place) })).filter((item) => Number.isFinite(item.distanceM)));
  const candidates=selectBalancedCandidates(rawCandidates,shortlistLimit,mealPolicy);

  const baseMeta = { discovered:discovered?.length || 0, candidates:candidates.length, routed:0, confirmedRoutes:0, estimatedRoutes:0, unavailableRoutes:0, fallbackRoutes:0, reason:null };
  if (!candidates.length) return withMeta([], { ...baseMeta, reason:'NO_CANDIDATES', routeStats:cachedRoutes.stats });

  const routedResults = await mapLimit(candidates, cfg.routeConcurrency, async (item) => ({ ...item, originRoute:await cachedRoutes.getRoute({ origin:input.origin, destination:item.place, mode:input.transport }) }));
  const routeValues = routedResults.filter((x)=>x.status === 'fulfilled').map((x)=>x.value);
  baseMeta.confirmedRoutes = routeValues.filter((x)=>x.originRoute?.providerStatus === 'confirmed').length;
  baseMeta.estimatedRoutes = routeValues.filter((x)=>x.originRoute?.providerStatus === 'estimated').length;
  baseMeta.fallbackRoutes = routeValues.filter((x)=>x.originRoute?.fallbackReason).length;
  baseMeta.unavailableRoutes = routeValues.filter((x)=>x.originRoute?.providerStatus === 'unavailable').length + routedResults.filter((x)=>x.status === 'rejected').length;
  const routed = routeValues.filter((item) => item.originRoute?.providerStatus !== 'unavailable' && item.originRoute?.durationMin <= cfg.maxOutboundMin);
  baseMeta.routed = routed.length;
  if (!routed.some((item)=>isCore(item.place)) && routed.length) return withMeta([], { ...baseMeta, reason:'NO_CORE_PLACES', routeStats:cachedRoutes.stats });
  if (routed.length < 2) return withMeta([], { ...baseMeta, reason:'ROUTE_UNAVAILABLE', routeStats:cachedRoutes.stats });

  const ranked = selectBaseCandidates(routed, input, effectivePreference);
  const lodgingNeeded = input.tripSpan === 'overnight' || input.accommodation;
  const lodgingCandidates = lodgingNeeded ? await placeProvider.getLodgingCandidates({ lat:input.origin.lat, lng:input.origin.lng, radius:cfg.candidateRadiusM, page:1, size:12 }) : [];
  const lodgingPool = uniqById((lodgingCandidates || []).filter((place) => hasValidCoordinates(place) && place.openInfo?.status !== 'confirmed_closed'));
  if (lodgingNeeded && !lodgingPool.length) return withMeta([], { ...baseMeta, reason:'NO_LODGING', routeStats:cachedRoutes.stats });

  const mealCount = mealPolicy.requiredMeals;
  const javaDiagnostics={attempted:0,accepted:0,empty:0,failed:0,skipped:0,reasons:[]};
  const strategies = buildPersonalizedStrategies(effectivePreference, input);
  const micro = minutesBetween(input.startAt, input.endAt) < 180;
  const builtPlans = [];
  const usedIds = new Set();
  const rng = createRng(cfg.seed);

  for (const strategy of strategies) {
    const strategyPreference = preferenceForStrategy(effectivePreference, strategy);
    let strategyRanked = selectBaseCandidates(routed, input, strategyPreference);

    if (strategy.id === 'discovery') {
      const preferredFresh = strategyRanked.filter((item) => !usedIds.has(item.place.id));
      const familiar = strategyRanked.filter((item) => usedIds.has(item.place.id));
      const freshPool = shuffle(preferredFresh.slice(0, Math.max(8, preferredFresh.length)), rng);
      strategyRanked = [...freshPool, ...familiar, ...strategyRanked.filter((item)=>!preferredFresh.includes(item) && !familiar.includes(item))];
    }

    const baseTarget = personalizedTargetCount({ tripSpan:input.tripSpan, preference:effectivePreference, strategy, micro });
    // Two separate meals span at least six clock hours; a long-day plan needs
    // enough sightseeing stops to bridge the interval without hours of idle waiting.
    const target = mealCount>=2 && input.tripSpan==='day' && minutesBetween(input.startAt,input.endAt)>=480
      ? Math.min(strategyRanked.length,Math.max(baseTarget,7)) : baseTarget;
    let selected = strategyRanked.slice(0, Math.min(target, strategyRanked.length));
    selected = input.tripSpan === 'overnight'
      ? arrangeOvernightMeals(selected, strategyRanked, input, mealCount)
      : composeDaySelection(selected, strategyRanked, mealPolicy, Math.min(target,strategyRanked.length));

    const legacyBaseBuffer = strategy.legacyType === 'slow'
      ? cfg.slowSafetyBufferMin
      : strategy.legacyType === 'full' ? cfg.fullSafetyBufferMin : cfg.randomSafetyBufferMin;
    const safetyBufferMin = strategySafetyBuffer(legacyBaseBuffer, effectivePreference, strategy);
    const minCount = input.tripSpan === 'overnight' ? 3 : 2;
    const buildOptions = {
      type:strategy.legacyType,
      strategy,
      effectivePreference,
      theme:strategy.label,
      selected,
      input,
      routeProvider:cachedRoutes,
      safetyBufferMin,
      mealPolicy,
      lodgingCandidates:lodgingPool,
    };
    let plan = await tryBuildWithTrim(buildOptions, minCount);
    if (!plan) {
      plan = input.accommodation
        ? await recoverLodgingCourse({buildOptions,ranked:strategyRanked,target,minCount,priorPlans:builtPlans})
        : await recoverDayCourse({buildOptions, ranked:strategyRanked,target,minCount,priorPlans:builtPlans});
    }

    // All supported course modes are eligible. The lodging/overnight variants
    // are decomposed into fixed-endpoint Java runs and verified with TEUM routes.
    const javaEnabled = cfg.javaOptimization !== false
      && (typeof window !== 'undefined' || typeof cfg.javaOptimizerFetch === 'function');
    let javaStatus=javaEnabled?'not_selected':'disabled';
    let javaReason=javaEnabled?'BASELINE_PREFERRED':'DISABLED';
    if (javaEnabled) {
      javaDiagnostics.attempted++;
      try {
        const javaProposals = input.accommodation
          ? await optimizeLodgingCourseInJava({plan,buildOptions,ranked:strategyRanked,
              strategyPreference,target,safetyBufferMin,config:cfg,minCount})
          : await optimizeDayInJava({
              ranked:strategyRanked.map((item)=>({ ...item,
                estimatedDwellMin:dwellMinutes(item.place,effectivePreference,strategy,{micro}) })),
              input,effectivePreference:strategyPreference,strategy,target,
              safetyBufferMin,minCount,mealCount,mealPolicy,
              fetchImpl:cfg.javaOptimizerFetch || globalThis.fetch,
              endpoint:cfg.javaOptimizerEndpoint || '/api/algorithm/optimize',
              timeoutMs:cfg.javaTimeoutMs || 1800,beamWidth:cfg.beamWidth || 20,
            });
        if(!javaProposals.length) {javaDiagnostics.empty++;javaReason='NO_VALID_JAVA_PROPOSAL';}
        let currentScore=scoreVerifiedDayPlan(plan,strategyPreference,input.origin,input.moods);
        for (const candidate of javaProposals) {
          // Validate the candidate for the selected lodging first. Only rebuild
          // alternative hotel choices after confirming a genuine improvement.
          let verified = candidate.verified || (input.accommodation
            ? await buildDayPlan({...buildOptions,selected:candidate.selected,
                lodging:plan?.lodging,lodgingOptions:plan?.lodgingOptions||[],
                title:strategyTitle(strategy,candidate.selected,input.tripSpan)})
            : await tryBuildWithTrim({ ...buildOptions, selected:candidate.selected }, minCount));
          if (!verified || !validatePlanComposition(verified,mealPolicy).ok) continue;
          let candidateScore=scoreVerifiedDayPlan(verified,strategyPreference,input.origin,input.moods);
          if(candidateScore>currentScore+1e-7) {
            if(input.accommodation) {
              const lodgings=await buildWithValidatedLodgings(buildOptions,candidate.selected,
                strategyTitle(strategy,candidate.selected,input.tripSpan));
              if(!lodgings || !validatePlanComposition(lodgings,mealPolicy).ok) continue;
              verified=lodgings;
              candidateScore=scoreVerifiedDayPlan(verified,strategyPreference,input.origin,input.moods);
              if(candidateScore<=currentScore+1e-7) continue;
            }
            javaDiagnostics.accepted++;
            javaStatus='adopted';javaReason=null;
            verified.algorithmOptimization = { ...candidate.diagnostic, verified:true,
              baselineScore:currentScore,finalScore:candidateScore };
            plan=verified; currentScore=candidateScore;
          }
        }
      } catch(error) {
        javaDiagnostics.failed++;
        javaStatus='fallback';javaReason=error?.name==='AbortError' ? 'TIMEOUT'
          : String(error?.message||'').includes('JAVA_ENGINE_VERSION_MISMATCH') ? 'JAVA_ENGINE_VERSION_MISMATCH' : 'JAVA_API_ERROR';
        javaDiagnostics.reasons.push(javaReason);
        if (cfg.logJavaFallback) console.warn('Java optimizer fallback:',error.message);
      }
    } else javaDiagnostics.skipped++;

    if (plan && strategy.id !== 'signature' && builtPlans.some((other)=>overlapRatio(plan, other) > .82)) {
      const alternatives = strategyRanked.filter((item)=>!builtPlans.some((other)=>other.places.some((p)=>p.place.id === item.place.id)));
      if (alternatives.length >= minCount) {
        const candidateSlice = strategy.id === 'discovery'
          ? shuffle(alternatives, rng).slice(0, target)
          : uniqById([
              ...strategyRanked.slice(0, Math.max(1, Math.floor(target * 0.4))),
              ...alternatives,
            ]).slice(0, target);
        const alternativeSelected = input.tripSpan === 'overnight'
          ? arrangeOvernightMeals(candidateSlice, strategyRanked, input, mealCount)
          : composeDaySelection(candidateSlice, strategyRanked,mealPolicy,Math.min(target,strategyRanked.length));
        plan = await tryBuildWithTrim({
          type:strategy.legacyType,
          strategy,
          effectivePreference,
          theme:strategy.label,
          selected:alternativeSelected,
          input,
          routeProvider:cachedRoutes,
          safetyBufferMin,
          mealPolicy,
          lodgingCandidates:lodgingPool,
        }, minCount) || plan;
      }
    }

    // An otherwise-valid result may still duplicate a previous course. Search
    // another feasible combination instead of silently returning one fewer card.
    if (plan && builtPlans.some((other)=>overlapRatio(plan,other)>0.82)) {
      const alternative=input.accommodation
        ? await recoverLodgingCourse({buildOptions,ranked:strategyRanked,target,minCount,priorPlans:builtPlans})
        : await recoverDayCourse({ buildOptions, ranked:strategyRanked, target,minCount,priorPlans:builtPlans });
      if (alternative) plan=alternative;
    }

    if (plan) {
      // Diversity substitutions may replace an accepted Java plan: report the final source.
      plan.algorithmDiagnostics={status:plan.algorithmOptimization?'adopted':(javaStatus==='adopted'?'replaced':javaStatus),
        reason:plan.algorithmOptimization?null:(javaStatus==='adopted'?'DIVERSITY_REPLACED':javaReason)};
      plan.composition={core:plan.places.filter((entry)=>isCore(entry.place)).length,
        meals:plan.places.filter((entry)=>isMeal(entry.place)).length,
        cafes:plan.places.filter((entry)=>visitRole(entry.place)==='cafe').length};
      if(mealPolicy.missingMealCandidates) plan.warnings=[...new Set([...(plan.warnings||[]),'식사 후보가 없어 식사 장소는 포함되지 않았습니다.'])];
      plan.recommendationReason = personalizationReason(effectivePreference, input, strategy);
      plan.personalizationSource = effectivePreference?.source || 'neutral';
      builtPlans.push(plan);
      for (const entry of plan.places || []) usedIds.add(entry.place.id);
    }
  }

  const plans = builtPlans.filter((plan)=>plan.returnAt <= input.endAt && validatePlanComposition(plan,mealPolicy).ok);
  plans.forEach((plan) => {
    plan.routeDiagnostics = buildRouteDiagnostics(plan, input);
    if (Array.isArray(plan.lodgingVariants)) {
      plan.lodgingVariants = plan.lodgingVariants.map((variant) => ({
        ...variant,
        lodgingOptions:plan.lodgingOptions,
        routeDiagnostics:buildRouteDiagnostics(variant, input),
      }));
    }
  });
  const finalRoutes = plans.flatMap((plan) => plan.routeDiagnostics || []);
  const walkingRoutes = finalRoutes.filter((item) => item.mode === 'walk' && item.requestedMode === 'transit');
  const estimatedFinalRoutes = finalRoutes.filter((item) => item.providerStatus === 'estimated');
  const fallbackDetails = estimatedFinalRoutes.filter((item) => item.reason).map((item) => ({ from:item.from, to:item.to, reason:item.reason }));
  return withMeta(plans, {
    ...baseMeta,
    reason:plans.length ? null : (!routed.some((item)=>isCore(item.place))?'NO_CORE_PLACES':'WINDOW_OR_MEAL_CONSTRAINT'),
    routeStats:cachedRoutes.stats,
    walkingRoutes:walkingRoutes.length,
    estimatedFinalRoutes:estimatedFinalRoutes.length,
    fallbackDetails,
    lodgingOptions:plans.length ? Math.max(...plans.map((plan) => plan.lodgingOptions?.length || 0)) : 0,
    javaOptimizedPlans:plans.filter((p)=>p.algorithmOptimization?.engine === 'java').length,
    javaDiagnostics,
    requestedCourseCount:strategies.length, generatedCourseCount:plans.length,
    incompleteCourseCount:Math.max(0,strategies.length-plans.length),
    mealPolicy:{requiredMeals:mealPolicy.requiredMeals,maxMeals:mealPolicy.maxMeals,minCore:mealPolicy.minCore,missingMealCandidates:mealPolicy.missingMealCandidates},
  });
}
