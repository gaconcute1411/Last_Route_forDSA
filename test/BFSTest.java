import graph.BFS;
import graph.Graph;
import graph.RouteStrategy;
import graph.SampleMaps;
import model.Edge;
import model.Node;
import model.RoadStatus;

import java.util.EnumSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/**
 * Test hồi quy (regression) cho BFS và bản đồ mẫu.
 * Các kết quả mong đợi được chốt từ bản BFS hiện tại trên main:
 * nếu ai đó sửa Graph/BFS làm thay đổi hành vi, test sẽ báo FAIL.
 */
public final class BFSTest {

    private BFSTest() {
    }

    public static void run() {
        System.out.println("BFSTest");
        sampleMapSize();
        goldenRoutes();
        neverUsesBlockedRoad();
        everyRouteIsValid();
        bfsIsShortestForAllPairs();
        edgeCases();
    }

    // ---------- Bản đồ mẫu ----------
    private static void sampleMapSize() {
        Graph city = SampleMaps.createCity();
        int edges = 0;
        int survivors = 0;
        for (String name : city.getNodeNames()) {
            edges += city.getNeighbors(name).size();
            survivors += city.getNode(name).getSurvivorCount();
        }
        TestUtils.checkEquals("sample map has 13 locations", 13, city.getNodeNames().size());
        TestUtils.checkEquals("sample map has 22 roads", 22, edges / 2);
        TestUtils.checkEquals("sample map has 15 survivors", 15, survivors);
    }

    // ---------- 12 kết quả mẫu: 4 tuyến x 3 strategy ----------
    private static void goldenRoutes() {
        Graph city = SampleMaps.createCity();

        expect(city, "Hospital", "SafeZone", RouteStrategy.SAFE, "Hospital", "Apartment", "Store", "SafeZone");
        expect(city, "Hospital", "SafeZone", RouteStrategy.DIRECT, "Hospital", "Store", "SafeZone");
        expect(city, "Hospital", "SafeZone", RouteStrategy.EMERGENCY, "Hospital", "Store", "SafeZone");

        expect(city, "Hospital", "School", RouteStrategy.SAFE);
        expect(city, "Hospital", "School", RouteStrategy.DIRECT, "Hospital", "Factory", "Highway", "Stadium", "School");
        expect(city, "Hospital", "School", RouteStrategy.EMERGENCY, "Hospital", "Factory", "Highway", "School");

        expect(city, "Hospital", "Bunker", RouteStrategy.SAFE);
        expect(city, "Hospital", "Bunker", RouteStrategy.DIRECT, "Hospital", "Apartment", "Police", "Airport", "Bunker");
        expect(city, "Hospital", "Bunker", RouteStrategy.EMERGENCY, "Hospital", "Apartment", "Police", "Airport", "Bunker");

        expect(city, "Harbor", "Bunker", RouteStrategy.SAFE);
        expect(city, "Harbor", "Bunker", RouteStrategy.DIRECT, "Harbor", "Police", "Airport", "Bunker");
        expect(city, "Harbor", "Bunker", RouteStrategy.EMERGENCY, "Harbor", "Police", "Airport", "Bunker");
    }

    private static void expect(Graph g, String from, String to, RouteStrategy s, String... expected) {
        List<String> actual = TestMaps.names(BFS.findRoute(g, from, to, s));
        TestUtils.checkEquals("route " + from + " -> " + to + " [" + s + "]", List.of(expected), actual);
    }

    // ---------- Tính chất chung của mọi route ----------
    private static void neverUsesBlockedRoad() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                for (RouteStrategy s : RouteStrategy.values()) {
                    LinkedList<Node> route = BFS.findRoute(city, from, to, s);
                    for (int i = 0; i + 1 < route.size(); i++) {
                        RoadStatus st = statusBetween(city, route.get(i).getName(), route.get(i + 1).getName());
                        if (st == RoadStatus.BLOCKED) {
                            ok = false;
                        }
                    }
                }
            }
        }
        TestUtils.check("no route (all pairs, all strategies) crosses a BLOCKED road", ok);
    }

    private static void everyRouteIsValid() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                for (RouteStrategy s : RouteStrategy.values()) {
                    LinkedList<Node> route = BFS.findRoute(city, from, to, s);
                    if (route.isEmpty()) {
                        continue;
                    }
                    if (!route.getFirst().getName().equals(from) || !route.getLast().getName().equals(to)) {
                        ok = false;
                    }
                    for (int i = 0; i + 1 < route.size(); i++) {
                        RoadStatus st = statusBetween(city, route.get(i).getName(), route.get(i + 1).getName());
                        if (st == null || !allowed(st, s)) {
                            ok = false;
                        }
                    }
                }
            }
        }
        TestUtils.check("every route starts/ends correctly and only uses roads its strategy allows", ok);
    }

    // ---------- Oracle: BFS phải ngắn nhất, so với liệt kê toàn bộ đường đi ----------
    private static void bfsIsShortestForAllPairs() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (RouteStrategy s : RouteStrategy.values()) {
            Set<RoadStatus> allowed = allowedStatuses(s);
            for (String from : city.getNodeNames()) {
                for (String to : city.getNodeNames()) {
                    int shortest = -1; // -1 = không có đường
                    for (List<String> path : TestMaps.allSimplePaths(city, from, to, allowed)) {
                        if (shortest == -1 || path.size() - 1 < shortest) {
                            shortest = path.size() - 1;
                        }
                    }
                    int bfsHops = BFS.findRoute(city, from, to, s).size() - 1; // rỗng → -1
                    if (bfsHops != shortest) {
                        ok = false;
                    }
                }
            }
        }
        TestUtils.check("BFS hops == shortest of ALL simple paths (169 pairs x 3 strategies)", ok);
    }

    private static Set<RoadStatus> allowedStatuses(RouteStrategy s) {
        switch (s) {
            case SAFE:
                return EnumSet.of(RoadStatus.SAFE);
            case DIRECT:
                return EnumSet.of(RoadStatus.SAFE, RoadStatus.DANGEROUS);
            default:
                return EnumSet.of(RoadStatus.SAFE, RoadStatus.DANGEROUS, RoadStatus.INFESTED);
        }
    }

    // ---------- Trường hợp biên ----------
    private static void edgeCases() {
        Graph city = SampleMaps.createCity();
        TestUtils.check("unknown start returns empty route",
                BFS.findRoute(city, "Mars", "School", RouteStrategy.EMERGENCY).isEmpty());
        TestUtils.check("unknown destination returns empty route",
                BFS.findRoute(city, "Hospital", "Mars", RouteStrategy.EMERGENCY).isEmpty());
        TestUtils.checkEquals("from == to returns [from]", List.of("Hospital"),
                TestMaps.names(BFS.findRoute(city, "Hospital", "Hospital", RouteStrategy.SAFE)));
        TestUtils.check("null names return empty route",
                BFS.findRoute(city, null, "School", RouteStrategy.SAFE).isEmpty()
                        && BFS.findRoute(city, "Hospital", null, RouteStrategy.SAFE).isEmpty());
        TestUtils.check("null graph returns empty route",
                BFS.findRoute(null, "Hospital", "School", RouteStrategy.SAFE).isEmpty());
        TestUtils.check("null strategy throws IllegalArgumentException (audit G4)", nullStrategyThrows(city));
    }

    private static boolean nullStrategyThrows(Graph city) {
        try {
            BFS.findRoute(city, "Hospital", "School", null);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    // ---------- Helpers ----------
    private static RoadStatus statusBetween(Graph g, String a, String b) {
        for (Edge e : g.getNeighbors(a)) {
            if (e.getDestination().getName().equals(b)) {
                return e.getStatus();
            }
        }
        return null;
    }

    private static boolean allowed(RoadStatus st, RouteStrategy s) {
        switch (s) {
            case SAFE:
                return st == RoadStatus.SAFE;
            case DIRECT:
                return st == RoadStatus.SAFE || st == RoadStatus.DANGEROUS;
            default:
                return st != RoadStatus.BLOCKED;
        }
    }
}
