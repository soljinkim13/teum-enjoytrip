/** Shared visit-role and meal-window policy, independent of either optimizer. */
const SLOTS = [
  { id:'lunch', from:11*60+30, to:14*60+30 },
  { id:'dinner', from:17*60+30, to:20*60+30 },
];
const CORE = new Set(['attraction','culture','event','course','shopping']);
const CAFE = /(?:카페|커피|찻집|티룸|coffee|cafe|café|베이커리|디저트|스타벅스|투썸|빵집)/i;
export function visitRole(place) {
  const explicit=place?.visitRole;
  if (['core','meal','cafe'].includes(explicit)) return explicit;
  if(place?.type === 'cafe')return 'cafe';
  if (place?.type === 'food') {
    const title=String(place?.title || '');
    const category=String(place?.categoryPath || '');
    return CAFE.test(`${title} ${category}`) ? 'cafe' : 'meal';
  }
  return CORE.has(place?.type) ? 'core' : 'other';
}
export const isMeal = (place) => visitRole(place)==='meal';
export const isCore = (place) => visitRole(place)==='core';
export function buildMealPolicy(input, availablePlaces=[]) {
  const day=input.tripSpan !== 'overnight';
  const start=new Date(input.startAt), end=new Date(input.endAt);
  // TourAPI itinerary is based in Korea; do not depend on the test/server timezone.
  const clockParts=Object.fromEntries(new Intl.DateTimeFormat('en-GB',{timeZone:'Asia/Seoul',hour:'2-digit',minute:'2-digit',hourCycle:'h23'}).formatToParts(start).map((part)=>[part.type,part.value]));
  const startClock=Number(clockParts.hour)*60+Number(clockParts.minute);
  const duration=Math.max(0,(end.getTime()-start.getTime())/60000);
  const slots=day ? SLOTS.flatMap((slot)=>{
    // A complete 45-minute meal must fit inside the user's trip AND this slot.
    const from=Math.max(0,slot.from-startClock);
    const to=Math.min(duration,slot.to-startClock);
    return to-from>=45 ? [{id:slot.id,fromMin:Math.round(from),toMin:Math.round(to)}] : [];
  }) : [];
  const availableMealCount=availablePlaces.filter(isMeal).length;
  const hasMeal=availableMealCount>0;
  // Overnight itineraries should offer one meal on each day when enough actual
  // restaurant candidates exist. Their Korean-local slots are validated during
  // full itinerary building, after the lodging boundary is known.
  const requested=day ? (hasMeal ? slots.length : 0) : Math.min(2,availableMealCount);
  return {
    slots, requiredMeals:requested,
    maxMeals:day ? slots.length : 2,
    minCore:1,
    preferredCore:duration>=240 ? 2 : 1,
    day,
    missingMealCandidates:day && slots.length>0 && !hasMeal,
  };
}
export function inspectSelected(items,policy) {
  const places=items.map((item)=>item.place||item);
  const core=places.filter(isCore).length, meals=places.filter(isMeal).length;
  return {core,meals,valid:core>=policy.minCore && meals<=policy.maxMeals && meals>=policy.requiredMeals};
}
export function validatePlanComposition(plan,policy,{checkSlots=true}={}) {
  if (!plan?.places?.length) return {ok:false,reason:'EMPTY_PLAN'};
  const entries=plan.places;
  const counts=inspectSelected(entries.map((entry)=>entry.place),policy);
  if(counts.core<policy.minCore) return {ok:false,reason:'INSUFFICIENT_CORE',...counts};
  if(counts.meals>policy.maxMeals) return {ok:false,reason:'TOO_MANY_MEALS',...counts};
  if(counts.meals<policy.requiredMeals) return {ok:false,reason:'MEAL_REQUIRED',...counts};
  if(checkSlots && policy.day && policy.slots.length) {
    const startMs=new Date(plan.startAt).getTime();
    const matched=new Set();
    for(const entry of entries.filter((e)=>isMeal(e.place))) {
      const arrive=(new Date(entry.arriveAt).getTime()-startMs)/60000;
      const leave=(new Date(entry.leaveAt).getTime()-startMs)/60000;
      const slot=policy.slots.find((s)=>!matched.has(s.id)&&arrive>=s.fromMin-1e-6&&leave<=s.toMin+1e-6);
      if(!slot) return {ok:false,reason:'MEAL_OUTSIDE_WINDOW',...counts};
      matched.add(slot.id);
    }
    if(policy.slots.length && matched.size<policy.requiredMeals) return {ok:false,reason:'MEAL_SLOT_MISSING',...counts};
  }
  return {ok:true,reason:null,...counts};
}
