import { visitRole } from './mealPolicy.js';
/** Preserve tourist attractions before route calls; never let food take all K slots. */
export function selectBalancedCandidates(items,limit,policy) {
  const sorted=[...items].sort((a,b)=>a.distanceM-b.distanceM);
  const groups={core:[],meal:[],cafe:[],other:[]};
  for(const item of sorted) groups[visitRole(item.place)]?.push(item);
  const mealReserve=Math.min(groups.meal.length, Math.max(policy.requiredMeals, policy.slots.length ? 2 : 0));
  const cafeReserve=groups.cafe.length ? 1 : 0;
  const coreReserve=Math.min(groups.core.length,Math.max(policy.minCore,limit-mealReserve-cafeReserve));
  const picks=[...groups.core.slice(0,coreReserve),...groups.meal.slice(0,Math.min(mealReserve,limit-coreReserve)),
    ...groups.cafe.slice(0,Math.max(0,limit-coreReserve-mealReserve))];
  const used=new Set(picks.map((p)=>p.place.id));
  for(const item of [...groups.core,...groups.meal,...groups.cafe,...groups.other].sort((a,b)=>a.distanceM-b.distanceM)) {
    if(picks.length>=limit) break;
    if(used.has(item.place.id)) continue;
    // Avoid filling a shortfall with unlimited restaurants.
    if(visitRole(item.place)==='meal' && picks.filter((p)=>visitRole(p.place)==='meal').length>=Math.max(mealReserve,policy.maxMeals+1)) continue;
    picks.push(item);used.add(item.place.id);
  }
  return picks.sort((a,b)=>a.distanceM-b.distanceM).slice(0,limit);
}
