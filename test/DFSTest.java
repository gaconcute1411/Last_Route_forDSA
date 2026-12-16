import graph.BFS;
import graph.DFS;
import graph.Graph;
import graph.RouteStrategy;
import graph.SampleMaps;
import model.RoadStatus;

import java.util.List;
import java.util.Set;

/** Test cho DFS.reachableNodes / DFS.isReachable. */
public final class DFSTest {

    private DFSTest() {
    }

    public static void run() {
        System.out.println("DFSTest");
        sampleMapFullyConnected();
        blockedRoadsIsolateNode();
        cycleDoesNotLoopForever();
        unknownNodes();
        agreesWithBfsEmergency();
        resultIsStableAndReadOnly();
    }

    private static void sampleMapFullyConnected() {
        Graph city = SampleMaps.createCity();
        Set<String> r = DFS.reachableNodes(city, "Hospital");
        TestUtils.checkEquals("from Hospital all 13 locations are reachable", 13, r.size());
        TestUtils.check("Bunker reachable via Airport despite BLOCKED Harbor-Bunker",
                DFS.isReachable(city, "Harbor", "Bunker"));
        TestUtils.check("start node is included in the result", r.contains("Hospital"));
    }

    // A -SAFE- B, A -BLOCKED- C, B -BLOCKED- C  → C bị cô lập
    private static void blockedRoadsIsolateNode() {
        Graph g = new Graph();
        g.addNode("A");
        g.addNode("B");
        g.addNode("C");
        g.addRoad("A", "B", RoadStatus.SAFE, 1);
        g.addRoad("A", "C", RoadStatus.BLOCKED, 1);
        g.addRoad("B", "C", RoadStatus.BLOCKED, 1);

        TestUtils.checkEquals("node behind BLOCKED roads is not reachable", Set.of("A", "B"),
                Set.copyOf(DFS.reachableNodes(g, "A")));
        TestUtils.check("isReachable(A, C) is false", !DFS.isReachable(g, "A", "C"));
        TestUtils.checkEquals("isolated node only reaches itself", Set.of("C"),
                Set.copyOf(DFS.reachableNodes(g, "C")));
    }

    // Chu trình A-B-C-A, INFESTED vẫn đi được
    private static void cycleDoesNotLoopForever() {
        Graph g = new Graph();
        g.addNode("A");
        g.addNode("B");
        g.addNode("C");
        g.addRoad("A", "B", RoadStatus.SAFE, 1);
        g.addRoad("B", "C", RoadStatus.INFESTED, 1);
        g.addRoad("C", "A", RoadStatus.DANGEROUS, 1);
        TestUtils.checkEquals("cycle visits each node once (INFESTED is passable)", 3,
                DFS.reachableNodes(g, "A").size());
    }

    private static void unknownNodes() {
        Graph city = SampleMaps.createCity();
        TestUtils.check("unknown start returns empty set", DFS.reachableNodes(city, "Mars").isEmpty());
        TestUtils.check("unknown destination is not reachable", !DFS.isReachable(city, "Hospital", "Mars"));
        TestUtils.check("null graph returns empty set", DFS.reachableNodes(null, "Hospital").isEmpty());
    }

    // DFS (bỏ BLOCKED) phải cùng kết luận với BFS EMERGENCY (cũng chỉ bỏ BLOCKED)
    private static void agreesWithBfsEmergency() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                boolean dfs = DFS.isReachable(city, from, to);
                boolean bfs = !BFS.findRoute(city, from, to, RouteStrategy.EMERGENCY).isEmpty();
                if (dfs != bfs) {
                    ok = false;
                }
            }
        }
        TestUtils.check("DFS.isReachable agrees with BFS EMERGENCY for all 169 pairs", ok);
    }

    private static void resultIsStableAndReadOnly() {
        Graph city = SampleMaps.createCity();
        List<String> first = List.copyOf(DFS.reachableNodes(city, "Hospital"));
        List<String> second = List.copyOf(DFS.reachableNodes(city, "Hospital"));
        TestUtils.checkEquals("visit order is the same on every run", first, second);

        boolean readOnly;
        try {
            DFS.reachableNodes(city, "Hospital").add("Hack");
            readOnly = false;
        } catch (UnsupportedOperationException e) {
            readOnly = true;
        }
        TestUtils.check("returned set cannot be modified", readOnly);
    }
}
