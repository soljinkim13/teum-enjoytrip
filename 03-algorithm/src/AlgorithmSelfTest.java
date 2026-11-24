import java.util.*;
public final class AlgorithmSelfTest {
  static void require(boolean condition,String message) { if(!condition) throw new AssertionError(message); }
  public static void main(String[] args) {
    // 0=origin, 1..4=places, 5=destination. Deliberately asymmetric duration matrix.
    double[][] m={
      {0,2,10,3,12,0}, {2,0,10,2,10,2}, {10,10,0,2,2,2},
      {3,2,2,0,10,10}, {12,10,2,10,0,3}, {0,2,2,10,3,0}};
    var places=List.of(new OptimizationEngine.Place("A","attraction",0.9,25),
      new OptimizationEngine.Place("B","food",0.8,25),new OptimizationEngine.Place("C","culture",0.7,25),
      new OptimizationEngine.Place("D","attraction",0.6,25));
    var request=new OptimizationEngine.Request(places,m,200,10,4,2,1,15,5,30);
    var run=OptimizationEngine.optimize(request);
    require(!run.proposals().isEmpty(),"Feasible plan expected");
    for(var p:run.proposals()) {
      require(p.ids().size()==new HashSet<>(p.ids()).size(),"Duplicate visit");
      require(p.totalMin()+10<=200,"Deadline violation");
      require(p.ids().contains("B"),"Required meal omitted");
      require(p.travelMin()<=p.initialTravelMin()+1e-9,"2-opt made route worse");
    }
    var x=OptimizationEngine.twoOpt(List.of(0,3,1,2),m,50);
    var y=OptimizationEngine.twoOpt(x,m,50);
    require(x.equals(y),"2-opt result should be local optimum");
    require(run.proposals().equals(OptimizationEngine.optimize(request).proposals()),"Nondeterminism");
    var impossible=new OptimizationEngine.Request(places,m,31,10,4,2,1,5,5,10);
    require(OptimizationEngine.optimize(impossible).proposals().isEmpty(),"Impossible window should return empty");
    // Real request validation, including duplicate IDs and matrix size.
    Map<String,Object> input = Map.of("places",List.of(Map.of("id","A","type","food","score",.5,"dwellMin",10)),
      "travelTimeMatrix",List.of(List.of(0,1,0),List.of(1,0,1),List.of(0,1,0)),
      "availableMinutes",120);
    require(OptimizationEngine.optimize(OptimizationEngine.fromJson(input)).proposals().size()==1,"JSON schema mapping failed");
    // Food-heavy scenario: a hard tourist minimum and a one-meal upper bound.
    var mixed=List.of(new OptimizationEngine.Place("CORE1","core",.8,30),
      new OptimizationEngine.Place("CORE2","core",.7,30),
      new OptimizationEngine.Place("LUNCH","meal",.95,40),
      new OptimizationEngine.Place("EXTRA_FOOD","meal",.95,40));
    var foodMatrix=new double[6][6];
    for(int i=0;i<6;i++)for(int j=0;j<6;j++)foodMatrix[i][j]=i==j?0:10;
    var constrained=new OptimizationEngine.Request(mixed,foodMatrix,180,10,3,2,1,20,10,15,
      1,1,List.of(new OptimizationEngine.MealSlot("lunch",50,120)));
    var constrainedRun=OptimizationEngine.optimize(constrained);
    require(!constrainedRun.proposals().isEmpty(),"Meal-constrained Beam should find a valid core + lunch route");
    for(var plan:constrainedRun.proposals()) {
      int mealN=0,coreN=0,previous=0,dwellElapsed=0;double traveled=0;
      for(var id:plan.ids()) {
        int index=-1;for(int k=0;k<mixed.size();k++)if(mixed.get(k).id().equals(id))index=k;
        require(index>=0,"Unexpected id in Java proposal");
        var place=mixed.get(index);traveled+=foodMatrix[previous][index+1];
        if(place.type().equals("meal")) {
          mealN++;
          require(traveled+dwellElapsed>=50 && traveled+dwellElapsed+place.dwellMin()<=120,
            "Java meal must arrive and finish within its meal slot");
        } else coreN++;
        dwellElapsed+=place.dwellMin();previous=index+1;
      }
      require(mealN==1 && coreN>=1,"No all-food or overfed Java plans");
    }
    // A numerically shorter reversal would move lunch outside the lunch slot.
    var directed=new double[5][5]; // start, 3 places, terminal
    for(int i=0;i<5;i++)for(int j=0;j<5;j++)directed[i][j]=i==j?0:10;
    directed[0][2]=1;directed[2][1]=1;directed[1][3]=1;directed[3][4]=1;
    var scoped=List.of(new OptimizationEngine.Place("A","core",.6,30),
      new OptimizationEngine.Place("MEAL","meal",.6,40),new OptimizationEngine.Place("C","core",.6,30));
    var scopedReq=new OptimizationEngine.Request(scoped,directed,270,0,3,3,1,10,5,10,1,1,
      List.of(new OptimizationEngine.MealSlot("lunch",125,190)));
    var initialOrder=List.of(0,1,2);
    var optimizedOrder=OptimizationEngine.twoOptConstrained(initialOrder,scopedReq);
    require(!optimizedOrder.equals(List.of(1,0,2)),"2-opt cannot move lunch to a position requiring over 100 minutes of idle waiting");
    var foodOnly=List.of(new OptimizationEngine.Place("F1","meal",.9,20),
      new OptimizationEngine.Place("F2","meal",.9,20));
    var foodOnlyMatrix=new double[4][4];
    for(int i=0;i<4;i++)for(int j=0;j<4;j++)foodOnlyMatrix[i][j]=i==j?0:5;
    var impossibleCore=new OptimizationEngine.Request(foodOnly,foodOnlyMatrix,200,0,2,2,1,10,5,10,
      1,1,List.of(new OptimizationEngine.MealSlot("lunch",40,120)));
    require(OptimizationEngine.optimize(impossibleCore).proposals().isEmpty(),"Food-only input must be rejected");
    // A restaurant reached before lunch must be scheduled to wait, matching JS.
    // start -> lunch 10m, wait 50m, dine 40m, return 10m = 110m.
    var waitingMeal=List.of(new OptimizationEngine.Place("EARLY_LUNCH","meal",0.8,40));
    double[][] waitMatrix={{0,10,0},{10,0,10},{0,10,0}};
    var waitReq=new OptimizationEngine.Request(waitingMeal,waitMatrix,120,0,1,1,1,5,2,10,
      0,1,List.of(new OptimizationEngine.MealSlot("lunch",60,130)));
    var waitPlans=OptimizationEngine.optimize(waitReq).proposals();
    require(!waitPlans.isEmpty(),"Beam Search must support waiting until a valid meal window");
    require(Math.abs(waitPlans.get(0).totalMin()-110)<1e-7,"Waiting time must be included in elapsed itinerary time");
    System.out.printf("Java tests PASS: %d viable proposals; constrained=%d; expansions=%d%n",
      run.proposals().size(),constrainedRun.proposals().size(),run.expandedStates());
  }
}
