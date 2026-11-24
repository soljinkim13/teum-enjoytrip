import java.util.*;
/** Deterministic educational comparison; synthetic data, no live Kakao. */
public final class AlgorithmComparison {
  private static double value(List<Integer> seq,OptimizationEngine.Request req) {
    double score=0,travel=0; int prev=0; int dwell=0;
    for(int idx:seq) {var p=req.places().get(idx);score+=100*p.score();dwell+=p.dwellMin();travel+=req.minutes()[prev][idx+1];prev=idx+1;}
    travel+=req.minutes()[prev][req.places().size()+1];
    if(dwell+travel+req.safetyBufferMin()>req.availableMinutes()) return Double.NEGATIVE_INFINITY;
    return score-0.4*travel;
  }
  private static void exact(List<Integer> selected,long mask,int depth,OptimizationEngine.Request req,double[] max) {
    if(!selected.isEmpty()) max[0]=Math.max(max[0],value(selected,req));
    if(depth>=req.targetCount()) return;
    for(int i=0;i<req.places().size();i++) if((mask & (1L<<i))==0) {
      selected.add(i);exact(selected,mask|(1L<<i),depth+1,req,max);selected.remove(selected.size()-1);
    }
  }
  private static List<Integer> greedy(OptimizationEngine.Request req) {
    var sorted=new ArrayList<Integer>(); for(int i=0;i<req.places().size();i++) sorted.add(i);
    sorted.sort(Comparator.comparingDouble((Integer i)->req.places().get(i).score()).reversed());
    var seq=new ArrayList<Integer>();
    for(int i:sorted) {seq.add(i);if(value(seq,req)==Double.NEGATIVE_INFINITY) seq.remove(seq.size()-1);
      if(seq.size()==req.targetCount())break;
    } return seq;
  }
  private static double pathTravel(List<Integer> seq,double[][] m) {
    int prev=0; double total=0;for(int i:seq){total+=m[prev][i+1];prev=i+1;}return total+m[prev][m.length-1];
  }
  private static List<Integer> nearest(List<Integer> selected,double[][] m) {
    var remains=new HashSet<>(selected);var order=new ArrayList<Integer>();int current=0;
    while(!remains.isEmpty()) {
      final int origin=current;
      int next=remains.stream().min(Comparator.<Integer>comparingDouble(i->m[origin][i+1]).thenComparingInt(i->i)).orElseThrow();
      order.add(next); remains.remove(next);current=next+1;
    }return order;
  }
  public static void main(String[] args) {
    var places=List.of(new OptimizationEngine.Place("A","culture",.95,80),new OptimizationEngine.Place("B","culture",.70,40),
      new OptimizationEngine.Place("C","attraction",.69,40),new OptimizationEngine.Place("D","culture",.68,40),
      new OptimizationEngine.Place("E","attraction",.66,40));
    double[][] m=new double[7][7];for(int i=0;i<7;i++)for(int j=0;j<7;j++)m[i][j]=i==j?0:10;
    for(int j=1;j<=5;j++){m[0][j]=j==1?1:(j==2?1:2);m[j][6]=2;}
    for(int j=2;j<=5;j++)for(int k=2;k<=5;k++)if(j!=k)m[j][k]=4;
    var req=new OptimizationEngine.Request(places,m,100,0,2,1,0,20,6,20);
    var greedy=greedy(req); double greedyScore=value(greedy,req);
    double[] exact={Double.NEGATIVE_INFINITY};exact(new ArrayList<>(),0,0,req,exact);
    var beam=OptimizationEngine.optimize(req);
    if(beam.proposals().isEmpty())throw new AssertionError("Beam empty");
    double beamScore=beam.proposals().get(0).utility();
    if(beamScore<greedyScore+1e-9)throw new AssertionError("Beam did not improve greedy on synthetic fixture");
    if(beamScore>exact[0]+1e-7)throw new AssertionError("Beam beat the exact optimum");
    int[] coordinates={0,1,2,3,4,0}; double[][] routeMatrix=new double[6][6];
    for(int i=0;i<6;i++)for(int j=0;j<6;j++)routeMatrix[i][j]=Math.abs(coordinates[i]-coordinates[j]);
    List<Integer> route=List.of(0,2,1,3);
    double original=pathTravel(route,routeMatrix);var nn=nearest(route,routeMatrix);
    var optimized=OptimizationEngine.twoOpt(route,routeMatrix,20);
    double shorter=pathTravel(optimized,routeMatrix);
    if(shorter>=original-1e-9)throw new AssertionError("Expected measurable 2-opt improvement");
    System.out.println(Json.stringify(Map.of("description","Synthetic five-place comparison; not live API",
      "greedyUtility",greedyScore,"exactUtility",exact[0],"beamUtility",beamScore,
      "beamWithinExact",beamScore<=exact[0]+1e-9,"2optInitialTravel",original,
      "2optFinalTravel",shorter,"nearestTravel",pathTravel(nn,routeMatrix),"beamExpandedStates",beam.expandedStates())));
    for(int width:new int[]{1,5,10,20,50}) {
      var config=new OptimizationEngine.Request(places,m,100,0,2,1,0,width,6,20);
      var run=OptimizationEngine.optimize(config);
      System.out.println(Json.stringify(Map.of("beamWidth",width,"bestUtility",run.proposals().isEmpty()?0:run.proposals().get(0).utility(),
        "expandedStates",run.expandedStates(),"beamNanos",run.beamNanos(),"twoOptNanos",run.twoOptNanos())));
    }
  }
}
