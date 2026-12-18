import graph.BFS;
import graph.DFS;
import graph.Graph;
import graph.LevelMaps;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteStrategy;
import graph.SampleMaps;
import graph.SearchStep;
import graph.SearchTrace;
import model.Node;
import model.RoadStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Test cho trace từng bước của BFS/DFS và thành phần liên thông (L-07). */
public final class SearchTraceTest {

    private SearchTraceTest() {
    }

    public static void run() {
        System.out.println("SearchTraceTest");
        bfsTraceMatchesFindRoute();
        bfsTraceQueueIsFifo();
        bfsTraceNoRoute();
        dfsTraceMatchesPlanner();
        dfsTraceHasBacktrack();
        componentsIgnoreBlocked();
        componentsOnLevel3();
        traceComponentsSteps();
        traceIsReadOnly();
    }

    private static List<String> names(List<Node> route) {
        List<String> result = new ArrayList<>();
        for (Node node : route) {
            result.add(node.getName());
        }
        return result;
    }

    private static void bfsTraceMatchesFindRoute() {
        Graph city = SampleMaps.createCity();
        String[][] pairs = {{"Hospital", "Stadium"}, {"Church", "School"}, {"Store", "Bunker"}};
        for (String[] pair : pairs) {
            for (RouteStrategy strategy : RouteStrategy.values()) {
                SearchTrace trace = BFS.trace(city, pair[0], pair[1], strategy);
                TestUtils.checkEquals("BFS.trace = findRoute " + pair[0] + "->" + pair[1] + " " + strategy,
                        names(BFS.findRoute(city, pair[0], pair[1], strategy)), trace.getResult().getNodeIds());
            }
        }
    }

    private static void bfsTraceQueueIsFifo() {
        SearchTrace trace = BFS.trace(LevelMaps.level1(), "Hospital", "Checkpoint", RouteStrategy.EMERGENCY);
        List<SearchStep> steps = trace.getSteps();
        TestUtils.checkEquals("first step enqueues the start", SearchStep.Kind.ENQUEUE, steps.get(0).getKind());
        TestUtils.checkEquals("second step visits the start", "Hospital", steps.get(1).getNode());
        TestUtils.checkEquals("queue after Hospital's neighbours", List.of("Pharmacy", "Parking"),
                steps.get(3).getContainer());
        // VISIT luôn lấy phần tử ĐẦU hàng đợi của bước trước (FIFO)
        boolean fifo = true;
        for (int i = 1; i < steps.size(); i++) {
            SearchStep step = steps.get(i);
            if (step.getKind() == SearchStep.Kind.VISIT) {
                List<String> before = steps.get(i - 1).getContainer();
                fifo &= !before.isEmpty() && before.get(0).equals(step.getNode());
            }
        }
        TestUtils.check("every VISIT polls the head of the queue", fifo);
        SearchStep last = steps.get(steps.size() - 1);
        TestUtils.checkEquals("last step is FOUND at the goal", "Checkpoint", last.getNode());
        TestUtils.checkEquals("route on level 1 has 3 roads", 3, trace.getResult().getHops());
    }

    private static void bfsTraceNoRoute() {
        SearchTrace trace = BFS.trace(SampleMaps.createCity(), "Hospital", "Nowhere", RouteStrategy.SAFE);
        TestUtils.check("unknown target: not reachable", !trace.getResult().isReachable());
        TestUtils.checkEquals("unknown target: one FOUND step", 1, trace.getSteps().size());
    }

    private static void dfsTraceMatchesPlanner() {
        Graph g = LevelMaps.level2();
        SearchTrace trace = DFS.traceLowestZombies(g, "Camp", "Shelter");
        TestUtils.checkEquals("DFS trace result = RoutePlanner LOWEST_ZOMBIES",
                RoutePlanner.plan(g, "Camp", "Shelter", RouteObjective.LOWEST_ZOMBIES).getNodeIds(),
                trace.getResult().getNodeIds());
        Graph city = SampleMaps.createCity();
        TestUtils.checkEquals("DFS trace on sample city Hospital->Stadium",
                RoutePlanner.plan(city, "Hospital", "Stadium", RouteObjective.LOWEST_ZOMBIES).getNodeIds(),
                DFS.traceLowestZombies(city, "Hospital", "Stadium").getResult().getNodeIds());
    }

    private static void dfsTraceHasBacktrack() {
        SearchTrace trace = DFS.traceLowestZombies(LevelMaps.level2(), "Camp", "Shelter");
        int visits = 0;
        int backtracks = 0;
        boolean stackOk = true;
        for (SearchStep step : trace.getSteps()) {
            List<String> stack = step.getContainer();
            if (step.getKind() == SearchStep.Kind.VISIT) {
                visits++;
                stackOk &= stack.get(stack.size() - 1).equals(step.getNode()); // vừa push lên đỉnh
            } else if (step.getKind() == SearchStep.Kind.BACKTRACK) {
                backtracks++;
                stackOk &= !stack.contains(step.getNode()); // vừa pop khỏi stack
            }
        }
        TestUtils.check("DFS trace contains BACKTRACK steps", backtracks > 0);
        TestUtils.checkEquals("every push except the start is popped", visits - 1, backtracks);
        TestUtils.check("VISIT pushes on top, BACKTRACK pops", stackOk);
        TestUtils.checkEquals("stack starts with the start node", List.of("Camp"),
                trace.getSteps().get(0).getContainer());
    }

    private static void componentsIgnoreBlocked() {
        Graph g = new Graph();
        g.addNode("A");
        g.addNode("B");
        g.addNode("C");
        g.addNode("D");
        g.addRoad("A", "B", RoadStatus.INFESTED, 1);
        g.addRoad("B", "C", RoadStatus.BLOCKED, 1);
        g.addRoad("C", "D", RoadStatus.SAFE, 1);
        List<Set<String>> components = DFS.connectedComponents(g);
        TestUtils.checkEquals("BLOCKED road splits into 2 components", 2, components.size());
        TestUtils.checkEquals("first component", Set.of("A", "B"), Set.copyOf(components.get(0)));
        TestUtils.checkEquals("second component", Set.of("C", "D"), Set.copyOf(components.get(1)));
        TestUtils.checkEquals("null graph: no component", 0, DFS.connectedComponents(null).size());
        TestUtils.checkEquals("sample city is one component", 1,
                DFS.connectedComponents(SampleMaps.createCity()).size());
    }

    private static void componentsOnLevel3() {
        Graph g = LevelMaps.level3();
        TestUtils.checkEquals("level 3 starts as one component", 1, DFS.connectedComponents(g).size());
        int collapsed = 0;
        for (String[] bridge : LevelMaps.level3BridgeOrder()) {
            g.updateRoad(bridge[0], bridge[1], RoadStatus.BLOCKED, 0);
            collapsed++;
            int expected = collapsed < 3 ? 1 : 2;
            TestUtils.checkEquals("level 3 after " + collapsed + " bridge(s) fall", expected,
                    DFS.connectedComponents(g).size());
        }
    }

    private static void traceComponentsSteps() {
        Graph g = LevelMaps.level3();
        for (String[] bridge : LevelMaps.level3BridgeOrder()) {
            g.updateRoad(bridge[0], bridge[1], RoadStatus.BLOCKED, 0);
        }
        SearchTrace trace = DFS.traceComponents(g);
        int newComponents = 0;
        int visits = 0;
        for (SearchStep step : trace.getSteps()) {
            if (step.getKind() == SearchStep.Kind.NEW_COMPONENT) {
                newComponents++;
            } else if (step.getKind() == SearchStep.Kind.VISIT) {
                visits++;
            }
        }
        TestUtils.checkEquals("traceComponents: one NEW_COMPONENT per region", 2, newComponents);
        TestUtils.checkEquals("traceComponents: each node visited once", 10, visits);
        TestUtils.check("traceComponents: no route result", trace.getResult() == null);
        TestUtils.checkEquals("traceComponents: ends with FOUND", SearchStep.Kind.FOUND,
                trace.getSteps().get(trace.getSteps().size() - 1).getKind());
    }

    private static void traceIsReadOnly() {
        SearchTrace trace = BFS.trace(LevelMaps.level1(), "Hospital", "Checkpoint", RouteStrategy.SAFE);
        boolean rejected = false;
        try {
            trace.getSteps().clear();
        } catch (UnsupportedOperationException e) {
            rejected = true;
        }
        TestUtils.check("trace steps are read-only", rejected);
    }
}
