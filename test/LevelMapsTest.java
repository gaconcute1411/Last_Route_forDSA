import graph.BFS;
import graph.DFS;
import graph.Graph;
import graph.LevelMaps;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteResult;
import graph.RouteStrategy;
import graph.SampleMaps;
import model.RoadStatus;

import java.util.List;

/** Test cho bản đồ của 3 màn (L-06). */
public final class LevelMapsTest {

    private LevelMapsTest() {
    }

    public static void run() {
        System.out.println("LevelMapsTest");
        sizes();
        everyLevelStartsReachable();
        level1FuelIsTight();
        level2BfsDiffersFromDfs();
        level3HasThreeSurvivors();
        eachCallReturnsNewGraph();
        sampleCityUnchanged();
    }

    private static void sizes() {
        TestUtils.checkEquals("level 1 has 7 locations", 7, LevelMaps.level1().getNodeNames().size());
        TestUtils.checkEquals("level 2 has 9 locations", 9, LevelMaps.level2().getNodeNames().size());
        TestUtils.checkEquals("level 3 has 11 locations", 11, LevelMaps.level3().getNodeNames().size());
    }

    private static void everyLevelStartsReachable() {
        TestUtils.check("level 1: start reaches goal",
                DFS.isReachable(LevelMaps.level1(), LevelMaps.LEVEL1_START, LevelMaps.LEVEL1_GOAL));
        TestUtils.check("level 2: start reaches goal",
                DFS.isReachable(LevelMaps.level2(), LevelMaps.LEVEL2_START, LevelMaps.LEVEL2_GOAL));
        TestUtils.check("level 3: start reaches goal",
                DFS.isReachable(LevelMaps.level3(), LevelMaps.LEVEL3_START, LevelMaps.LEVEL3_GOAL));
    }

    private static void level1FuelIsTight() {
        Graph g = LevelMaps.level1();
        int hops = BFS.findRoute(g, LevelMaps.LEVEL1_START, LevelMaps.LEVEL1_GOAL, RouteStrategy.EMERGENCY).size() - 1;
        TestUtils.checkEquals("level 1: fewest roads to the checkpoint is 3", 3, hops);
    }

    private static void level2BfsDiffersFromDfs() {
        Graph g = LevelMaps.level2();
        RouteResult bfs = RoutePlanner.plan(g, LevelMaps.LEVEL2_START, LevelMaps.LEVEL2_GOAL, RouteObjective.FEWEST_EDGES);
        RouteResult dfs = RoutePlanner.plan(g, LevelMaps.LEVEL2_START, LevelMaps.LEVEL2_GOAL, RouteObjective.LOWEST_ZOMBIES);
        TestUtils.checkEquals("level 2: BFS route", List.of("Camp", "Alley", "Mall", "Shelter"), bfs.getNodeIds());
        TestUtils.checkEquals("level 2: DFS route", List.of("Camp", "Subway", "Tunnel", "Farm", "Shelter"), dfs.getNodeIds());
        TestUtils.check("level 2: BFS uses fewer roads", bfs.getHops() < dfs.getHops());
        TestUtils.check("level 2: DFS meets fewer zombies", dfs.getEstimatedZombies() < bfs.getEstimatedZombies());
    }

    private static void level3HasThreeSurvivors() {
        Graph g = LevelMaps.level3();
        int survivors = 0;
        for (String name : g.getNodeNames()) {
            survivors += g.getNode(name).getSurvivorCount();
        }
        TestUtils.checkEquals("level 3 has 3 survivors", 3, survivors);
    }

    private static void eachCallReturnsNewGraph() {
        Graph first = LevelMaps.level3();
        first.updateRoad("Zoo", "Fort", RoadStatus.BLOCKED, 0);
        TestUtils.checkEquals("a new call is not affected by earlier changes",
                RoadStatus.SAFE, LevelMaps.level3().getRoad("Zoo", "Fort").getStatus());
    }

    private static void sampleCityUnchanged() {
        Graph city = SampleMaps.createCity();
        TestUtils.checkEquals("createCity still has 13 locations", 13, city.getNodeNames().size());
        TestUtils.checkEquals("createCity still has 22 roads", 22, city.getRoads().size());
    }
}
