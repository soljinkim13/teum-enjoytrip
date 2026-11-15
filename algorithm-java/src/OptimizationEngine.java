import java.util.*;

/** Java Beam Search and full-matrix asymmetric 2-opt with shared hard itinerary constraints. */
public final class OptimizationEngine {
  public record Place(String id, String type, double score, int dwellMin) {}
  public record MealSlot(String id, int fromMin, int toMin) {}
  public record Request(List<Place> places, double[][] minutes, int availableMinutes, int safetyBufferMin,
                        int targetCount, int minCount, int requiredFood, int beamWidth, int maxProposals, int maxPasses,
                        int minCoreVisits, int maxMealVisits, List<MealSlot> mealSlots) {
    // Source-compatible constructor for older comparison fixtures.
    public Request(List<Place> p,double[][] m,int available,int safety,int target,int minimum,int required,int beam,int proposals,int passes) {
      this(p,m,available,safety,target,minimum,required,beam,proposals,passes,0,target,List.of());
    }
  }
  public record Result(List<String> ids, double preferenceScore, double travelMin, double totalMin,
                       double utility, double initialTravelMin, boolean improvedByTwoOpt) {}
  public record Run(List<Result> proposals, int expandedStates, long beamNanos, long twoOptNanos) {}
  private record State(List<Integer> indices,long mask,int foods,int cores,int slotsMask,int dwell,double score,double travel,double waitMinutes) {}
  private record SlotMatch(int slot,double waitMinutes) {}

  private static boolean food(Place place) {return place.type.equals("food")||place.type.equals("meal");}
  private static boolean core(Place place) {return !food(place)&&!place.type.equals("cafe")&& !place.type.equals("other");}
  public static Request fromJson(Object input) {
    if(!(input instanceof Map<?,?> obj)) throw new IllegalArgumentException("Request object required");
    var rawPlaces=asList(obj.get("places"));
    if(rawPlaces.isEmpty()||rawPlaces.size()>22) throw new IllegalArgumentException("1..22 places required");
    var places=new ArrayList<Place>();var ids=new HashSet<String>();
    for(Object item:rawPlaces) {
      var place=asMap(item);String id=String.valueOf(place.get("id"));
      if(id.length()>128||id.isBlank()||!ids.add(id)) throw new IllegalArgumentException("Duplicate/invalid place id");
      double score=number(place.get("score")),dwell=number(place.get("dwellMin"));
      if(score<0||score>100||dwell<1||dwell>1440||dwell!=Math.floor(dwell))throw new IllegalArgumentException("Invalid score or dwell");
      places.add(new Place(id,String.valueOf(place.get("type")),score,(int)dwell));
    }
    int n=places.size();var rawMatrix=asList(obj.get("travelTimeMatrix"));
    if(rawMatrix.size()!=n+2) throw new IllegalArgumentException("Expected matrix of size places+2");
    var matrix=new double[n+2][n+2];
    for(int i=0;i<n+2;i++) {
      var row=asList(rawMatrix.get(i));if(row.size()!=n+2)throw new IllegalArgumentException("Non-square matrix");
      for(int j=0;j<n+2;j++) {
        matrix[i][j]=number(row.get(j));
        if(matrix[i][j]<0||matrix[i][j]>100_000)throw new IllegalArgumentException("Invalid travel duration");
      }
    }
    int available=integer(obj,"availableMinutes",120,10000,300);
    int safety=integer(obj,"safetyBufferMin",0,1000,0);
    int target=integer(obj,"targetCount",1,n,n);
    int min=integer(obj,"minCount",1,target,1);
    int required=integer(obj,"requiredFood",0,target,0);
    int beam=integer(obj,"beamWidth",1,100,10);
    int proposals=integer(obj,"maxProposals",1,20,5);
    int passes=integer(obj,"max2OptPasses",1,200,20);
    int coreMin=integer(obj,"minCoreVisits",0,target,0);
    int maxMeals=integer(obj,"maxMealVisits",0,target,target);
    var slots=new ArrayList<MealSlot>();
    if(obj.containsKey("mealSlots")) for(Object item:asList(obj.get("mealSlots"))) {
      var slot=asMap(item);
      int from=integer(slot,"fromMin",0,available,0),to=integer(slot,"toMin",0,available,available);
      if(from>=to)throw new IllegalArgumentException("Invalid meal slot window");
      if(slots.size()>=8)throw new IllegalArgumentException("Too many meal slots");
      slots.add(new MealSlot(String.valueOf(slot.get("id")),from,to));
    }
    if(available<=safety||required>maxMeals||required>slots.size()&&!slots.isEmpty())
      throw new IllegalArgumentException("Inconsistent hard constraints");
    return new Request(List.copyOf(places),matrix,available,safety,target,min,required,beam,proposals,passes,
      coreMin,maxMeals,List.copyOf(slots));
  }
  static Map<?,?> asMap(Object obj){if(!(obj instanceof Map<?,?> m))throw new IllegalArgumentException("Expected object");return m;}
  static List<?> asList(Object obj){if(!(obj instanceof List<?> l))throw new IllegalArgumentException("Expected array");return l;}
  static double number(Object obj){if(!(obj instanceof Number n)||!Double.isFinite(n.doubleValue()))throw new IllegalArgumentException("Expected finite number");return n.doubleValue();}
  static int integer(Map<?,?> obj,String key,int min,int max,int fallback){
    Object value=obj.get(key);if(value==null)return fallback;
    double d=number(value);if(d<min||d>max||d!=Math.floor(d))throw new IllegalArgumentException("Invalid "+key);return (int)d;
  }
  private static double pathTravel(List<Integer> seq,double[][] m){
    int previous=0;double total=0;for(int i:seq){total+=m[previous][i+1];previous=i+1;}return total+m[previous][m.length-1];
  }
  private static double utility(State state){return 100*state.score-0.4*state.travel;}
  private static double orderUtility(List<Integer> indices,Request req){
    double sum=0;for(int i:indices)sum+=req.places.get(i).score;return 100*sum-0.4*pathTravel(indices,req.minutes);
  }
  private static SlotMatch mealSlot(Request req,int alreadyUsed,double arrive,int dwell) {
    for(int i=0;i<req.mealSlots.size();i++) {
      var slot=req.mealSlots.get(i);
      if((alreadyUsed&(1<<i))!=0)continue;
      double wait=Math.max(0,slot.fromMin-arrive);
      // The Java search and JS real-route validator use the same <=100m wait rule.
      if(wait<=100+1e-9 && arrive+wait+dwell<=slot.toMin+1e-9)return new SlotMatch(i,wait);
    }
    return null;
  }
  /** Return >=0 waiting time only if route and meal windows are feasible. */
  private static double scheduleWait(List<Integer> indices,Request req){
    int previous=0,meals=0,cores=0,slots=0,dwell=0;double travel=0,waiting=0;
    for(int idx:indices){
      Place p=req.places.get(idx);
      travel+=req.minutes[previous][idx+1];
      double arrival=travel+dwell+waiting;
      if(food(p)) {
        meals++;
        if(meals>req.maxMealVisits)return -1;
        if(!req.mealSlots.isEmpty()) {
          SlotMatch match=mealSlot(req,slots,arrival,p.dwellMin);
          if(match==null)return -1;
          slots|=1<<match.slot;waiting+=match.waitMinutes;
        }
      } else if(core(p)) cores++;
      dwell+=p.dwellMin;previous=idx+1;
    }
    travel+=req.minutes[previous][req.places.size()+1];
    if(indices.size()<req.minCount || meals<req.requiredFood || cores<req.minCoreVisits
      || travel+dwell+waiting+req.safetyBufferMin>req.availableMinutes+1e-9)return -1;
    return waiting;
  }
  /** Full itinerary re-evaluation (including asymmetric travel and meal waiting). */
  private static boolean validOrder(List<Integer> indices,Request req){return scheduleWait(indices,req)>=0;}
  /** Public unconstrained baseline retained for educational comparisons. */
  public static List<Integer> twoOpt(List<Integer> indices,double[][] matrix,int maxPasses){
    return twoOptValid(indices,matrix,maxPasses,null);
  }
  /** Package-visible for a regression that forbids shorter, meal-slot-breaking reversals. */
  static List<Integer> twoOptConstrained(List<Integer> indices,Request req){
    if(!validOrder(indices,req))throw new IllegalArgumentException("Initial sequence is infeasible");
    return twoOptValid(indices,req.minutes,req.maxPasses,req);
  }
  private static List<Integer> twoOptValid(List<Integer> indices,double[][] matrix,int maxPasses,Request req){
    List<Integer> best=new ArrayList<>(indices);double length=pathTravel(best,matrix);
    for(int pass=0;pass<maxPasses;pass++) {
      List<Integer> improved=null;double candidateBest=length;
      for(int i=0;i<best.size()-1;i++)for(int j=i+1;j<best.size();j++) {
        var trial=new ArrayList<>(best);Collections.reverse(trial.subList(i,j+1));
        double cost=pathTravel(trial,matrix);
        if(cost+1e-9<candidateBest &&(req==null||validOrder(trial,req))){improved=trial;candidateBest=cost;}
      }
      if(improved==null)break;
      best=improved;length=candidateBest;
    }
    return List.copyOf(best);
  }
  private static final Comparator<State> PRIORITY=Comparator.<State>comparingDouble(OptimizationEngine::utility).reversed()
    .thenComparing(s->s.indices.toString());
  private static List<State> balancedBeam(List<State> expanded,int beamWidth){
    expanded.sort(PRIORITY);
    var leaders=new LinkedHashMap<String,State>();
    for(State s:expanded)leaders.putIfAbsent(s.foods+":"+Math.min(2,s.cores)+":"+s.slotsMask,s);
    var beam=new ArrayList<State>();var seen=new HashSet<State>();
    for(State s:leaders.values())if(beam.size()<beamWidth){beam.add(s);seen.add(s);}
    for(State s:expanded)if(beam.size()<beamWidth && seen.add(s))beam.add(s);
    beam.sort(PRIORITY);return List.copyOf(beam);
  }
  /** Stratified constrained Beam Search, then meal-time-safe 2-opt. */
  public static Run optimize(Request req){
    long start=System.nanoTime();
    int n=req.places.size();
    List<State> beam=List.of(new State(List.of(),0L,0,0,0,0,0,0,0));
    var terminals=new ArrayList<State>();int expansions=0;
    for(int depth=1;depth<=req.targetCount;depth++){
      var expanded=new ArrayList<State>();
      for(State state:beam)for(int i=0;i<n;i++) {
        if((state.mask&(1L<<i))!=0)continue;
        Place place=req.places.get(i);
        int previous=state.indices.isEmpty()?0:state.indices.get(state.indices.size()-1)+1;
        double travel=state.travel+req.minutes[previous][i+1];
        int dwell=state.dwell+place.dwellMin;
        expansions++;
        double waiting=state.waitMinutes;
        int meals=state.foods+(food(place)?1:0),cores=state.cores+(core(place)?1:0),slots=state.slotsMask;
        if(meals>req.maxMealVisits)continue;
        if(food(place) && !req.mealSlots.isEmpty()) {
          SlotMatch match=mealSlot(req,slots,travel+state.dwell+waiting,place.dwellMin);
          if(match==null)continue;
          slots|=1<<match.slot;waiting+=match.waitMinutes;
        }
        if(travel+dwell+waiting+req.minutes[i+1][n+1]+req.safetyBufferMin>req.availableMinutes+1e-9)continue;
        long mask=state.mask|(1L<<i);
        int availableCore=0,availableMeals=0;
        for(int j=0;j<n;j++)if((mask&(1L<<j))==0){
          if(core(req.places.get(j)))availableCore++;
          if(food(req.places.get(j)))availableMeals++;
        }
        int remaining=req.targetCount-depth;
        if(cores+Math.min(remaining,availableCore)<req.minCoreVisits)continue;
        if(meals+Math.min(remaining,availableMeals)<req.requiredFood)continue;
        var chosen=new ArrayList<>(state.indices);chosen.add(i);
        State next=new State(List.copyOf(chosen),mask,meals,cores,slots,dwell,state.score+place.score,travel,waiting);
        expanded.add(next);
        if(depth>=req.minCount && meals>=req.requiredFood && cores>=req.minCoreVisits)terminals.add(next);
      }
      if(expanded.isEmpty())break;
      beam=balancedBeam(expanded,req.beamWidth);
    }
    long beamNanos=System.nanoTime()-start;
    terminals.sort(PRIORITY);
    long optStart=System.nanoTime();
    var results=new ArrayList<Result>();var seen=new HashSet<Long>();
    for(State state:terminals) {
      if(results.size()>=req.maxProposals)break;
      if(!seen.add(state.mask))continue;
      if(!validOrder(state.indices,req))continue;
      var improved=twoOptValid(state.indices,req.minutes,req.maxPasses,req);
      if(!validOrder(improved,req))continue;
      double initial=pathTravel(state.indices,req.minutes),finalTravel=pathTravel(improved,req.minutes);
      var ids=new ArrayList<String>();for(int i:improved)ids.add(req.places.get(i).id);
      results.add(new Result(List.copyOf(ids),state.score,finalTravel,finalTravel+state.dwell+scheduleWait(improved,req),
        orderUtility(improved,req),initial,finalTravel+1e-9<initial));
    }
    results.sort(Comparator.comparingDouble(Result::utility).reversed());
    return new Run(List.copyOf(results),expansions,beamNanos,System.nanoTime()-optStart);
  }
  public static Map<String,Object> response(Run run){
    var items=new ArrayList<Map<String,Object>>();
    for(Result r:run.proposals)items.add(Map.of("ids",r.ids,"preferenceScore",r.preferenceScore,
      "estimatedTravelMin",r.travelMin,"estimatedTotalMin",r.totalMin,"utility",r.utility,
      "initialTravelMin",r.initialTravelMin,"improvedByTwoOpt",r.improvedByTwoOpt));
    return Map.of("algorithm","JAVA_BEAM_SEARCH_PLUS_2OPT","policyVersion","all-courses-v2","proposals",items,
      "expandedStates",run.expandedStates,"beamNanos",run.beamNanos,"twoOptNanos",run.twoOptNanos);
  }
}
