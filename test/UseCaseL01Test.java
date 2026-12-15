import graph.BFS;
import graph.DFS;
import graph.Graph;
import graph.RouteStrategy;
import graph.SampleMaps;
import model.Edge;
import model.Node;
import model.RoadStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Test theo kịch bản chơi (use case) cho L-01: dùng BFS/DFS trả lời các câu hỏi
 * mà GameEngine sẽ hỏi trong mission Hospital → Store → School → Stadium.
 *
 * <p>Graph hiện chưa có updateRoad (task D-02), nên kịch bản "đường đổi trạng thái"
 * được mô phỏng bằng cách dựng bản sao của createCity() với một số road bị ghi đè.
 */
public final class UseCaseL01Test {

    private UseCaseL01Test() {
    }

    public static void run() {
        System.out.println("UseCaseL01Test");
        uc1EverySafeZoneReachableFromSpawn();
        uc2AllSurvivorsCanBeRescued();
        uc3SafeOnlyPlayerHasOneExit();
        uc4MissionLegsExist();
        uc5AmbushStillHasEscape();
        uc6AmbushWithNoEscapeIsDetected();
        uc7InfestedRoadIsAShortcutButCostsCombat();
        uc8MediumMapStaysFast();
    }

    // UC1: vừa spawn ở Hospital, người chơi có đường tới cả 3 safe zone không?
    private static void uc1EverySafeZoneReachableFromSpawn() {
        Graph city = SampleMaps.createCity();
        Set<String> reach = DFS.reachableNodes(city, "Hospital");
        TestUtils.check("UC1 all 3 safe zones reachable from Hospital", reach.containsAll(SampleMaps.SAFE_ZONES));
    }

    // UC2: mọi survivor trên bản đồ đều có thể tới cứu (tổng 15)
    private static void uc2AllSurvivorsCanBeRescued() {
        Graph city = SampleMaps.createCity();
        int rescuable = 0;
        for (String name : DFS.reachableNodes(city, "Hospital")) {
            rescuable += city.getNode(name).getSurvivorCount();
        }
        TestUtils.checkEquals("UC2 all 15 survivors are on reachable locations", 15, rescuable);
    }

    // UC3: người chơi chỉ dám đi đường SAFE → chỉ về được SafeZone, không tới Stadium/Bunker
    private static void uc3SafeOnlyPlayerHasOneExit() {
        Graph city = SampleMaps.createCity();
        TestUtils.check("UC3 SAFE-only: SafeZone reachable",
                !BFS.findRoute(city, "Hospital", "SafeZone", RouteStrategy.SAFE).isEmpty());
        TestUtils.check("UC3 SAFE-only: Stadium NOT reachable",
                BFS.findRoute(city, "Hospital", "Stadium", RouteStrategy.SAFE).isEmpty());
        TestUtils.check("UC3 SAFE-only: Bunker NOT reachable",
                BFS.findRoute(city, "Hospital", "Bunker", RouteStrategy.SAFE).isEmpty());
    }

    // UC4: các chặng mission demo đều đi được (EMERGENCY = mọi đường trừ BLOCKED)
    private static void uc4MissionLegsExist() {
        Graph city = SampleMaps.createCity();
        String[][] legs = {{"Hospital", "Store"}, {"Store", "School"}, {"School", "Stadium"}};
        boolean ok = true;
        for (String[] leg : legs) {
            if (BFS.findRoute(city, leg[0], leg[1], RouteStrategy.EMERGENCY).isEmpty()) {
                ok = false;
            }
        }
        TestUtils.check("UC4 mission legs Hospital->Store->School->Stadium all exist", ok);
        TestUtils.checkEquals("UC4 School->Stadium direct road before ambush",
                List.of("School", "Stadium"),
                TestMaps.names(BFS.findRoute(city, "School", "Stadium", RouteStrategy.SAFE)));
    }

    // UC5: ambush theo contract §6: School–Stadium BLOCKED, School–Highway INFESTED
    private static void uc5AmbushStillHasEscape() {
        Map<String, RoadStatus> ambush = new HashMap<>();
        ambush.put(TestMaps.key("School", "Stadium"), RoadStatus.BLOCKED);
        ambush.put(TestMaps.key("School", "Highway"), RoadStatus.INFESTED);
        Graph after = TestMaps.copyCity(ambush);

        TestUtils.check("UC5 after ambush Stadium still reachable from School (DFS)",
                DFS.isReachable(after, "School", "Stadium"));
        TestUtils.check("UC5 after ambush no SAFE-only escape",
                BFS.findRoute(after, "School", "Stadium", RouteStrategy.SAFE).isEmpty());
        TestUtils.check("UC5 after ambush no DIRECT escape (only exit is INFESTED)",
                BFS.findRoute(after, "School", "Stadium", RouteStrategy.DIRECT).isEmpty());
        TestUtils.checkEquals("UC5 EMERGENCY escape goes through infested Highway",
                List.of("School", "Highway", "Stadium"),
                TestMaps.names(BFS.findRoute(after, "School", "Stadium", RouteStrategy.EMERGENCY)));
    }

    // UC6: thiết kế sai làm School bị nhốt → DFS phải phát hiện để GameEngine cảnh báo
    private static void uc6AmbushWithNoEscapeIsDetected() {
        Map<String, RoadStatus> trap = new HashMap<>();
        trap.put(TestMaps.key("School", "Stadium"), RoadStatus.BLOCKED);
        trap.put(TestMaps.key("School", "Highway"), RoadStatus.BLOCKED);
        Graph after = TestMaps.copyCity(trap);

        TestUtils.checkEquals("UC6 trapped School only reaches itself", Set.of("School"),
                Set.copyOf(DFS.reachableNodes(after, "School")));
        boolean anySafeZone = false;
        for (String zone : SampleMaps.SAFE_ZONES) {
            anySafeZone |= DFS.isReachable(after, "School", zone);
        }
        TestUtils.check("UC6 trapped School cannot reach any safe zone", !anySafeZone);
    }

    // UC7: INFESTED là đường tắt — EMERGENCY ngắn hơn DIRECT nhưng phải combat
    private static void uc7InfestedRoadIsAShortcutButCostsCombat() {
        Graph city = SampleMaps.createCity();
        List<Node> direct = BFS.findRoute(city, "Hospital", "School", RouteStrategy.DIRECT);
        List<Node> emergency = BFS.findRoute(city, "Hospital", "School", RouteStrategy.EMERGENCY);
        TestUtils.check("UC7 EMERGENCY route is shorter than DIRECT", emergency.size() < direct.size());
        TestUtils.check("UC7 EMERGENCY route uses an INFESTED road", usesStatus(city, emergency, RoadStatus.INFESTED));
        TestUtils.check("UC7 DIRECT route avoids INFESTED roads", !usesStatus(city, direct, RoadStatus.INFESTED));
    }

    // UC8: bản đồ lưới 30x30 (900 node, 1740 road) — DFS/BFS vẫn chạy nhanh
    private static void uc8MediumMapStaysFast() {
        int n = 30;
        Graph grid = new Graph();
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                grid.addNode(r + "," + c);
            }
        }
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                if (c + 1 < n) {
                    grid.addRoad(r + "," + c, r + "," + (c + 1), RoadStatus.SAFE, 1);
                }
                if (r + 1 < n) {
                    grid.addRoad(r + "," + c, (r + 1) + "," + c, RoadStatus.SAFE, 1);
                }
            }
        }
        long start = System.nanoTime();
        int reached = DFS.reachableNodes(grid, "0,0").size();
        int hops = BFS.findRoute(grid, "0,0", (n - 1) + "," + (n - 1), RouteStrategy.SAFE).size() - 1;
        long ms = (System.nanoTime() - start) / 1_000_000;

        TestUtils.checkEquals("UC8 grid 30x30: DFS reaches all 900 nodes", n * n, reached);
        TestUtils.checkEquals("UC8 grid 30x30: BFS corner-to-corner = 58 hops", 2 * (n - 1), hops);
        TestUtils.check("UC8 grid 30x30: finishes under 500 ms (took " + ms + " ms)", ms < 500);
    }

    // ---------- Helpers ----------

    private static boolean usesStatus(Graph g, List<Node> route, RoadStatus status) {
        for (int i = 0; i + 1 < route.size(); i++) {
            for (Edge e : g.getNeighbors(route.get(i).getName())) {
                if (e.getDestination().getName().equals(route.get(i + 1).getName()) && e.getStatus() == status) {
                    return true;
                }
            }
        }
        return false;
    }
}
