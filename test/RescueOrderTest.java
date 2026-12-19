import graph.Graph;
import graph.LevelMaps;
import graph.RescueOrderPlanner;
import graph.SearchStep;
import graph.SearchTrace;
import item.ItemSpawner;
import item.LootMap;
import model.RoadStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Test cho RescueOrderPlanner (Insertion Sort theo độ khẩn rồi khoảng cách) và đồ rơi theo màn (L-09). */
public final class RescueOrderTest {

    private RescueOrderTest() {
    }

    public static void run() {
        System.out.println("RescueOrderTest");
        urgentFirst();
        tieBrokenByDistance();
        unreachableGoesLast();
        traceRecordsSwaps();
        invalidInput();
        lootPerLevel();
    }

    private static Map<String, Integer> turns(String a, int ta, String b, int tb, String c, int tc) {
        Map<String, Integer> map = new HashMap<>();
        map.put(a, ta);
        map.put(b, tb);
        map.put(c, tc);
        return map;
    }

    private static void urgentFirst() {
        Graph g = LevelMaps.level4();
        List<String> order = RescueOrderPlanner.order(g, "Garage", turns("Bank", 9, "Cinema", 4, "Dock", 7));
        TestUtils.checkEquals("fewest turns left goes first", List.of("Cinema", "Dock", "Bank"), order);
    }

    private static void tieBrokenByDistance() {
        Graph g = LevelMaps.level4();
        // Bank cách Garage 2 road, Cinema 2 road, Dock 4 road
        TestUtils.checkEquals("distance Garage->Dock", 4, RescueOrderPlanner.distance(g, "Garage", "Dock"));
        List<String> order = RescueOrderPlanner.order(g, "Garage", turns("Dock", 5, "Bank", 5, "Cinema", 5));
        TestUtils.checkEquals("same turns: nearer first, then by name", List.of("Bank", "Cinema", "Dock"), order);
    }

    private static void unreachableGoesLast() {
        Graph g = LevelMaps.level4();
        g.updateRoad("Pool", "Cinema", RoadStatus.BLOCKED, 0);
        g.updateRoad("Cinema", "Zoo", RoadStatus.BLOCKED, 0);
        TestUtils.checkEquals("Cinema cut off", RescueOrderPlanner.UNREACHABLE,
                RescueOrderPlanner.distance(g, "Garage", "Cinema"));
        List<String> order = RescueOrderPlanner.order(g, "Garage", turns("Dock", 5, "Bank", 5, "Cinema", 5));
        TestUtils.checkEquals("unreachable location goes last", "Cinema", order.get(2));
    }

    private static void traceRecordsSwaps() {
        Graph g = LevelMaps.level4();
        // Thứ tự ban đầu theo tên: Bank, Cinema, Dock → cần đưa Dock (khẩn nhất) lên đầu
        SearchTrace trace = RescueOrderPlanner.trace(g, "Garage", turns("Bank", 9, "Cinema", 6, "Dock", 2));
        int swaps = 0;
        for (SearchStep step : trace.getSteps()) {
            if (step.getKind() == SearchStep.Kind.SWAP) {
                swaps++;
            }
        }
        TestUtils.checkEquals("trace starts from name order", List.of("Bank", "Cinema", "Dock"),
                trace.getSteps().get(0).getContainer());
        TestUtils.checkEquals("reverse order needs 3 swaps", 3, swaps);
        SearchStep last = trace.getSteps().get(trace.getSteps().size() - 1);
        TestUtils.checkEquals("trace ends with the sorted order", List.of("Dock", "Cinema", "Bank"), last.getContainer());
        TestUtils.checkEquals("trace agrees with order()",
                RescueOrderPlanner.order(g, "Garage", turns("Bank", 9, "Cinema", 6, "Dock", 2)), last.getContainer());
        TestUtils.check("sorting trace has no route", trace.getResult() == null);
    }

    private static void invalidInput() {
        TestUtils.checkEquals("null graph: empty order", 0, RescueOrderPlanner.order(null, "Garage", Map.of()).size());
        TestUtils.checkEquals("unknown start: empty order", 0,
                RescueOrderPlanner.order(LevelMaps.level4(), "Nowhere", Map.of("Bank", 1)).size());
        Map<String, Integer> withNull = new HashMap<>();
        withNull.put("Bank", null);
        boolean thrown = false;
        try {
            RescueOrderPlanner.order(LevelMaps.level4(), "Garage", withNull);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        TestUtils.check("null turns value is rejected", thrown);
    }

    private static void lootPerLevel() {
        List<String> spots = List.of("Pharmacy", "Garage");
        LootMap first = ItemSpawner.spawn(11L, spots);
        LootMap second = ItemSpawner.spawn(11L, List.of("Garage", "Pharmacy"));
        TestUtils.checkEquals("same seed + same spots: same loot (order of list does not matter)",
                first.peek("Pharmacy"), second.peek("Pharmacy"));
        TestUtils.check("level spot gets loot", !first.peek("Garage").isEmpty());
        TestUtils.check("spot outside the list has nothing", first.peek("Store").isEmpty());
        TestUtils.checkEquals("spawn(seed) still equals spawn(seed, lootLocations())",
                ItemSpawner.spawn(5L).peek("Store"), ItemSpawner.spawn(5L, ItemSpawner.lootLocations()).peek("Store"));
        boolean thrown = false;
        try {
            ItemSpawner.spawn(1L, null);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        TestUtils.check("null spot list is rejected", thrown);
    }
}
