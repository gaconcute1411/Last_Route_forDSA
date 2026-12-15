import graph.Graph;
import graph.RouteEvaluator;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteResult;
import graph.SampleMaps;
import model.Edge;
import model.Node;
import model.RoadStatus;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Test cho L-02: RouteEvaluator + RoutePlanner.
 *
 * <p>Ba lớp kiểm tra:
 * <ol>
 *   <li>Kết quả mẫu (golden) tính tay trên bản đồ mẫu — dùng để demo.</li>
 *   <li>Oracle độc lập trên MỌI cặp điểm: Dijkstra (số zombie tối thiểu) và liệt kê toàn bộ
 *       đường đi không cắt nhánh (route được chọn chính xác).</li>
 *   <li>Đồ thị nhỏ tự dựng cho từng tình huống thuật toán (không phụ thuộc giá trị 0/2/5 của bản đồ mẫu).</li>
 * </ol>
 */
public final class RoutePlannerTest {

    private static final Set<RoadStatus> PASSABLE =
            EnumSet.of(RoadStatus.SAFE, RoadStatus.DANGEROUS, RoadStatus.INFESTED);

    private RoutePlannerTest() {
    }

    public static void run() {
        System.out.println("RoutePlannerTest");
        evaluatorZombieEstimates();
        evaluatorComputesRouteNumbers();
        evaluatorRejectsInvalidRoute();
        goldenHospitalToSchool();
        goldenThirdTieBreak();
        lowestZombiesMatchesDijkstra();
        lowestZombiesMatchesBruteForce();
        fewestEdgesNeverLongerThanLowestZombies();
        sampleMapSearchesAreComplete();
        pruningKeepsEqualZombieShorterRoute();
        onlyInfestedRoadsStillFound();
        searchLimitStopsEarly();
        ambushEscapeRoute();
        edgeCases();
        resultIsStableAndReadOnly();
        plannerDoesNotModifyGraph();
    }

    // =============== RouteEvaluator ===============

    private static void evaluatorZombieEstimates() {
        Node dummy = new Node("X");
        TestUtils.checkEquals("zombiesOn SAFE = 0", 0, RouteEvaluator.zombiesOn(new Edge(dummy, RoadStatus.SAFE, 1)));
        TestUtils.checkEquals("zombiesOn DANGEROUS = 2", 2, RouteEvaluator.zombiesOn(new Edge(dummy, RoadStatus.DANGEROUS, 1)));
        TestUtils.checkEquals("zombiesOn INFESTED = 5", 5, RouteEvaluator.zombiesOn(new Edge(dummy, RoadStatus.INFESTED, 1)));

        boolean thrown = false;
        try {
            RouteEvaluator.zombiesOn(new Edge(dummy, RoadStatus.BLOCKED, 1));
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        TestUtils.check("zombiesOn BLOCKED throws (blocked road has no cost)", thrown);
    }

    private static void evaluatorComputesRouteNumbers() {
        Graph city = SampleMaps.createCity();
        // Hospital-Factory SAFE 4, Factory-Highway SAFE 5, Highway-School INFESTED 6
        RouteResult r = RouteEvaluator.evaluate(city, List.of("Hospital", "Factory", "Highway", "School"), true);
        TestUtils.checkEquals("evaluate: hops = 3", 3, r.getHops());
        TestUtils.checkEquals("evaluate: zombies = 0+0+5", 5, r.getEstimatedZombies());
        TestUtils.checkEquals("evaluate: distance = 4+5+6", 15, r.getTotalDistance());
        TestUtils.check("evaluate: empty route -> not reachable",
                !RouteEvaluator.evaluate(city, List.of(), true).isReachable());
    }

    private static void evaluatorRejectsInvalidRoute() {
        Graph city = SampleMaps.createCity();
        boolean thrown = false;
        try {
            RouteEvaluator.evaluate(city, List.of("Hospital", "Bunker"), true); // không có road
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        TestUtils.check("evaluate: non-adjacent locations throw", thrown);
    }

    // =============== Kết quả mẫu (demo thuyết trình) ===============

    private static void goldenHospitalToSchool() {
        Graph city = SampleMaps.createCity();
        RouteResult bfs = RoutePlanner.plan(city, "Hospital", "School", RouteObjective.FEWEST_EDGES);
        RouteResult dfs = RoutePlanner.plan(city, "Hospital", "School", RouteObjective.LOWEST_ZOMBIES);

        TestUtils.checkEquals("FEWEST_EDGES Hospital->School route",
                List.of("Hospital", "Factory", "Highway", "School"), bfs.getNodeIds());
        TestUtils.check("FEWEST_EDGES Hospital->School: 3 hops, 5 zombies",
                bfs.getHops() == 3 && bfs.getEstimatedZombies() == 5);

        TestUtils.checkEquals("LOWEST_ZOMBIES Hospital->School route (tie on 2 zombies -> fewer hops wins)",
                List.of("Hospital", "Factory", "Highway", "Stadium", "School"), dfs.getNodeIds());
        TestUtils.check("LOWEST_ZOMBIES Hospital->School: 4 hops, 2 zombies, distance 21",
                dfs.getHops() == 4 && dfs.getEstimatedZombies() == 2 && dfs.getTotalDistance() == 21);
    }

    // Apartment->Church: 2 route cùng 0 zombie, cùng 3 hops → "Police" < "Store"
    private static void goldenThirdTieBreak() {
        Graph city = SampleMaps.createCity();
        RouteResult r = RoutePlanner.plan(city, "Apartment", "Church", RouteObjective.LOWEST_ZOMBIES);
        TestUtils.checkEquals("tie-break by names: Apartment->Church picks Police route",
                List.of("Apartment", "Police", "Harbor", "Church"), r.getNodeIds());
    }

    // =============== Oracle trên mọi cặp điểm ===============

    private static void lowestZombiesMatchesDijkstra() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                RouteResult r = RoutePlanner.plan(city, from, to, RouteObjective.LOWEST_ZOMBIES);
                int expected = dijkstraMinZombies(city, from, to);
                int actual = r.isReachable() ? r.getEstimatedZombies() : -1;
                if (expected != actual) {
                    ok = false;
                }
            }
        }
        TestUtils.check("LOWEST_ZOMBIES zombie count == Dijkstra for all 169 pairs", ok);
    }

    private static void lowestZombiesMatchesBruteForce() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                List<String> expected = bestByRules(city, TestMaps.allSimplePaths(city, from, to, PASSABLE));
                List<String> actual = RoutePlanner.plan(city, from, to, RouteObjective.LOWEST_ZOMBIES).getNodeIds();
                if (!expected.equals(actual)) {
                    ok = false;
                }
            }
        }
        TestUtils.check("LOWEST_ZOMBIES exact route == brute force (no pruning) for all 169 pairs", ok);
    }

    private static void fewestEdgesNeverLongerThanLowestZombies() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                RouteResult fewest = RoutePlanner.plan(city, from, to, RouteObjective.FEWEST_EDGES);
                RouteResult lowest = RoutePlanner.plan(city, from, to, RouteObjective.LOWEST_ZOMBIES);
                if (fewest.isReachable() != lowest.isReachable() || fewest.getHops() > lowest.getHops()) {
                    ok = false;
                }
            }
        }
        TestUtils.check("FEWEST_EDGES hops <= LOWEST_ZOMBIES hops, same reachability (all pairs)", ok);
    }

    private static void sampleMapSearchesAreComplete() {
        Graph city = SampleMaps.createCity();
        boolean ok = true;
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                if (!RoutePlanner.plan(city, from, to, RouteObjective.LOWEST_ZOMBIES).isSearchComplete()) {
                    ok = false;
                }
            }
        }
        TestUtils.check("sample map never hits MAX_EXPLORED (searchComplete for all pairs)", ok);
    }

    // =============== Đồ thị nhỏ tự dựng ===============

    // S-B-C-T (2 zombie, 3 hops) được DFS thấy TRƯỚC; S-A-T (2 zombie, 2 hops) thấy SAU.
    // Nếu cắt nhánh bằng ">=" thì S-A-T bị cắt nhầm → trả route dài.
    private static void pruningKeepsEqualZombieShorterRoute() {
        Graph g = new Graph();
        for (String name : List.of("S", "A", "B", "C", "T")) {
            g.addNode(name);
        }
        g.addRoad("S", "B", RoadStatus.SAFE, 1);
        g.addRoad("B", "C", RoadStatus.SAFE, 1);
        g.addRoad("C", "T", RoadStatus.DANGEROUS, 1);
        g.addRoad("S", "A", RoadStatus.SAFE, 1);
        g.addRoad("A", "T", RoadStatus.DANGEROUS, 1);
        TestUtils.checkEquals("pruning uses '>' so equal-zombie shorter route is kept",
                List.of("S", "A", "T"), RoutePlanner.plan(g, "S", "T", RouteObjective.LOWEST_ZOMBIES).getNodeIds());
    }

    private static void onlyInfestedRoadsStillFound() {
        Graph g = new Graph();
        g.addNode("S");
        g.addNode("A");
        g.addNode("T");
        g.addRoad("S", "A", RoadStatus.INFESTED, 1);
        g.addRoad("A", "T", RoadStatus.INFESTED, 1);
        RouteResult r = RoutePlanner.plan(g, "S", "T", RouteObjective.LOWEST_ZOMBIES);
        TestUtils.check("only INFESTED roads: route still found with 10 zombies",
                r.isReachable() && r.getEstimatedZombies() == 10);
    }

    // Đồ thị đầy đủ 12 node toàn SAFE: hàng trăm triệu đường đi, và vì mọi route đều 0 zombie
    // nên không nhánh nào bị cắt → chắc chắn chạm MAX_EXPLORED.
    private static void searchLimitStopsEarly() {
        Graph g = new Graph();
        int n = 12;
        for (int i = 0; i < n; i++) {
            g.addNode("N" + i);
        }
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                g.addRoad("N" + i, "N" + j, RoadStatus.SAFE, 1);
            }
        }
        long start = System.nanoTime();
        RouteResult r = RoutePlanner.plan(g, "N0", "N" + (n - 1), RouteObjective.LOWEST_ZOMBIES);
        long ms = (System.nanoTime() - start) / 1_000_000;

        TestUtils.check("search limit: stops early with searchComplete = false", !r.isSearchComplete());
        TestUtils.check("search limit: still returns the best route found so far", r.isReachable());
        TestUtils.check("search limit: stops quickly (took " + ms + " ms)", ms < 2000);
    }

    // =============== Kịch bản game ===============

    // Sau ambush (contract §6) lối thoát duy nhất từ School là Highway (INFESTED)
    private static void ambushEscapeRoute() {
        Map<String, RoadStatus> ambush = new HashMap<>();
        ambush.put(TestMaps.key("School", "Stadium"), RoadStatus.BLOCKED);
        ambush.put(TestMaps.key("School", "Highway"), RoadStatus.INFESTED);
        Graph after = TestMaps.copyCity(ambush);

        RouteResult r = RoutePlanner.plan(after, "School", "Stadium", RouteObjective.LOWEST_ZOMBIES);
        TestUtils.checkEquals("after ambush: School->Stadium escapes via Highway",
                List.of("School", "Highway", "Stadium"), r.getNodeIds());
        TestUtils.checkEquals("after ambush: escape costs 5 + 2 = 7 zombies", 7, r.getEstimatedZombies());
    }

    // =============== Trường hợp biên ===============

    private static void edgeCases() {
        Graph city = SampleMaps.createCity();
        for (RouteObjective obj : RouteObjective.values()) {
            RouteResult unknown = RoutePlanner.plan(city, "Hospital", "Mars", obj);
            TestUtils.check(obj + ": unknown location -> not reachable, empty route",
                    !unknown.isReachable() && unknown.getNodeIds().isEmpty());

            RouteResult self = RoutePlanner.plan(city, "Hospital", "Hospital", obj);
            TestUtils.check(obj + ": from == to -> [Hospital], 0 hops, 0 zombies",
                    self.getNodeIds().equals(List.of("Hospital")) && self.getHops() == 0
                            && self.getEstimatedZombies() == 0);
        }

        Graph island = new Graph();
        island.addNode("A");
        island.addNode("B");
        island.addRoad("A", "B", RoadStatus.BLOCKED, 1);
        TestUtils.check("only BLOCKED road -> not reachable (both objectives)",
                !RoutePlanner.plan(island, "A", "B", RouteObjective.FEWEST_EDGES).isReachable()
                        && !RoutePlanner.plan(island, "A", "B", RouteObjective.LOWEST_ZOMBIES).isReachable());

        TestUtils.check("null graph -> not reachable",
                !RoutePlanner.plan(null, "A", "B", RouteObjective.FEWEST_EDGES).isReachable());

        boolean thrown = false;
        try {
            RoutePlanner.plan(city, "Hospital", "School", null);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        TestUtils.check("null objective throws IllegalArgumentException", thrown);
    }

    private static void resultIsStableAndReadOnly() {
        Graph city = SampleMaps.createCity();
        RouteResult first = RoutePlanner.plan(city, "Harbor", "Stadium", RouteObjective.LOWEST_ZOMBIES);
        RouteResult second = RoutePlanner.plan(city, "Harbor", "Stadium", RouteObjective.LOWEST_ZOMBIES);
        TestUtils.checkEquals("same input -> same route every time", first.getNodeIds(), second.getNodeIds());

        boolean readOnly;
        try {
            first.getNodeIds().add("Hack");
            readOnly = false;
        } catch (UnsupportedOperationException e) {
            readOnly = true;
        }
        TestUtils.check("RouteResult.nodeIds cannot be modified", readOnly);
    }

    // Edge hiện bất biến nên test này luôn pass; có ý nghĩa thật sau D-02 (Road sửa được).
    private static void plannerDoesNotModifyGraph() {
        Graph city = SampleMaps.createCity();
        String before = TestMaps.describe(city);
        for (String from : city.getNodeNames()) {
            for (String to : city.getNodeNames()) {
                RoutePlanner.plan(city, from, to, RouteObjective.FEWEST_EDGES);
                RoutePlanner.plan(city, from, to, RouteObjective.LOWEST_ZOMBIES);
            }
        }
        TestUtils.checkEquals("planning all pairs leaves the Graph unchanged", before, TestMaps.describe(city));
    }

    // =============== Oracle helpers ===============

    /** Một phần tử trong hàng đợi ưu tiên của Dijkstra. */
    private static class QueueItem {
        final String node;
        final int zombies;

        QueueItem(String node, int zombies) {
            this.node = node;
            this.zombies = zombies;
        }
    }

    /** Dijkstra với trọng số = số zombie trên road. Trả -1 nếu không tới được. */
    private static int dijkstraMinZombies(Graph g, String from, String to) {
        Map<String, Integer> best = new HashMap<>();
        PriorityQueue<QueueItem> queue = new PriorityQueue<>((a, b) -> Integer.compare(a.zombies, b.zombies));
        best.put(from, 0);
        queue.add(new QueueItem(from, 0));

        while (!queue.isEmpty()) {
            QueueItem item = queue.poll();
            if (item.zombies > best.get(item.node)) {
                continue; // bản ghi cũ, đã có đường tốt hơn
            }
            for (Edge e : g.getNeighbors(item.node)) {
                if (!e.getStatus().isPassable()) {
                    continue;
                }
                String next = e.getDestination().getName();
                int candidate = item.zombies + RouteEvaluator.zombiesOn(e);
                if (!best.containsKey(next) || candidate < best.get(next)) {
                    best.put(next, candidate);
                    queue.add(new QueueItem(next, candidate));
                }
            }
        }
        return best.containsKey(to) ? best.get(to) : -1;
    }

    /** Chọn route tốt nhất theo đúng luật của RoutePlanner, nhưng duyệt hết không cắt nhánh. */
    private static List<String> bestByRules(Graph g, List<List<String>> paths) {
        List<String> best = List.of();
        int bestZombies = 0;
        for (List<String> path : paths) {
            int zombies = RouteEvaluator.evaluate(g, path, true).getEstimatedZombies();
            if (best.isEmpty() || zombies < bestZombies
                    || (zombies == bestZombies && comesFirst(path, best))) {
                best = path;
                bestZombies = zombies;
            }
        }
        return best;
    }

    /** a đứng trước b nếu ngắn hơn, hoặc cùng độ dài và tên nhỏ hơn ở vị trí khác nhau đầu tiên. */
    private static boolean comesFirst(List<String> a, List<String> b) {
        if (a.size() != b.size()) {
            return a.size() < b.size();
        }
        for (int i = 0; i < a.size(); i++) {
            int compare = a.get(i).compareTo(b.get(i));
            if (compare != 0) {
                return compare < 0;
            }
        }
        return false;
    }
}
