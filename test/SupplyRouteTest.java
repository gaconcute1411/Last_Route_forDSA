import graph.Graph;
import graph.RouteEvaluator;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteResult;
import graph.SampleMaps;
import item.Inventory;
import item.Item;
import item.ItemSpawner;
import item.ItemType;
import item.LootMap;
import model.Edge;
import model.RoadStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Test cho L-04/L-05: route ghé điểm tiếp tế, và kịch bản route + nhặt đồ. */
public final class SupplyRouteTest {

    private static final int UNREACHABLE = 1_000_000;

    private SupplyRouteTest() {
    }

    public static void run() {
        System.out.println("SupplyRouteTest");
        goldenHospitalStoreSchool();
        repeatedRoadCountsTwice();
        unreachableLegs();
        supplyAtStartOrEnd();
        matchesFloydWarshall();
        rerouteAfterAmbush();
        missionRouteAndPickup();
    }

    private static void goldenHospitalStoreSchool() {
        Graph city = SampleMaps.createCity();
        String before = TestMaps.describe(city);
        RouteResult route = RoutePlanner.planViaSupply(city, "Hospital", "Store", "School");
        TestUtils.checkEquals("Hospital -> Store -> School route",
                List.of("Hospital", "Apartment", "Store", "Apartment", "Police", "Highway", "Stadium", "School"),
                route.getNodeIds());
        TestUtils.check("Hospital -> Store -> School: 7 hops, 2 zombies, distance 33",
                route.getHops() == 7 && route.getEstimatedZombies() == 2 && route.getTotalDistance() == 33);
        TestUtils.checkEquals("planViaSupply leaves the Graph unchanged", before, TestMaps.describe(city));
    }

    // Start - Middle - Target, Supply là ngõ cụt nối vào Middle: buộc đi Middle-Supply hai lần
    private static void repeatedRoadCountsTwice() {
        Graph graph = new Graph();
        for (String name : List.of("Start", "Middle", "Supply", "Target")) {
            graph.addNode(name);
        }
        graph.addRoad("Start", "Middle", RoadStatus.SAFE, 1);
        graph.addRoad("Middle", "Supply", RoadStatus.DANGEROUS, 3);
        graph.addRoad("Middle", "Target", RoadStatus.SAFE, 1);
        RouteResult route = RoutePlanner.planViaSupply(graph, "Start", "Supply", "Target");
        TestUtils.checkEquals("dead-end supply: walks back through Middle",
                List.of("Start", "Middle", "Supply", "Middle", "Target"), route.getNodeIds());
        TestUtils.check("road used twice counts twice (2 + 2 zombies, distance 8)",
                route.getEstimatedZombies() == 4 && route.getTotalDistance() == 8);
    }

    private static void unreachableLegs() {
        Graph graph = new Graph();
        for (String name : List.of("A", "B", "Island")) {
            graph.addNode(name);
        }
        graph.addRoad("A", "B", RoadStatus.SAFE, 1);
        graph.addRoad("B", "Island", RoadStatus.BLOCKED, 1);
        checkNotFound("supply behind BLOCKED road -> not reachable", graph, "A", "Island", "B");
        checkNotFound("target behind BLOCKED road -> not reachable", graph, "A", "B", "Island");
        checkNotFound("unknown supply -> not reachable", graph, "A", "Nowhere", "B");
        checkNotFound("null supply -> not reachable", graph, "A", null, "B");
        checkNotFound("null graph -> not reachable", null, "A", "B", "A");
    }

    private static void checkNotFound(String name, Graph graph, String from, String supply, String to) {
        RouteResult route = RoutePlanner.planViaSupply(graph, from, supply, to);
        TestUtils.check(name, !route.isReachable() && route.getNodeIds().isEmpty());
    }

    private static void supplyAtStartOrEnd() {
        Graph city = SampleMaps.createCity();
        List<String> direct = RoutePlanner.plan(city, "Hospital", "School", RouteObjective.LOWEST_ZOMBIES).getNodeIds();
        TestUtils.checkEquals("supply == from: same as plan()", direct,
                RoutePlanner.planViaSupply(city, "Hospital", "Hospital", "School").getNodeIds());
        TestUtils.checkEquals("supply == to: same as plan()", direct,
                RoutePlanner.planViaSupply(city, "Hospital", "School", "School").getNodeIds());
    }

    // Đáp án độc lập: Floyd-Warshall tính số zombie tối thiểu giữa mọi cặp điểm
    private static void matchesFloydWarshall() {
        Graph city = SampleMaps.createCity();
        List<String> names = new ArrayList<>(city.getNodeNames());
        int[][] zombies = floydWarshall(city, names);
        boolean allMatch = true;
        for (int from = 0; from < names.size(); from++) {
            for (int supply = 0; supply < names.size(); supply++) {
                for (int to = 0; to < names.size(); to++) {
                    RouteResult route = RoutePlanner.planViaSupply(
                            city, names.get(from), names.get(supply), names.get(to));
                    allMatch &= route.isReachable() && route.isSearchComplete()
                            && route.getNodeIds().contains(names.get(supply))
                            && route.getEstimatedZombies() == zombies[from][supply] + zombies[supply][to];
                }
            }
        }
        TestUtils.check("zombie count == Floyd-Warshall for all 2197 (from, supply, to)", allMatch);
    }

    private static int[][] floydWarshall(Graph graph, List<String> names) {
        int n = names.size();
        int[][] cost = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                cost[i][j] = i == j ? 0 : UNREACHABLE;
            }
            for (Edge edge : graph.getNeighbors(names.get(i))) {
                if (edge.getStatus().isPassable()) {
                    cost[i][names.indexOf(edge.getDestination().getName())] = RouteEvaluator.zombiesOn(edge);
                }
            }
        }
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    cost[i][j] = Math.min(cost[i][j], cost[i][k] + cost[k][j]);
                }
            }
        }
        return cost;
    }

    // Sau khi cứu survivor ở School: School-Stadium bị BLOCKED, chỉ còn thoát qua Highway
    private static void rerouteAfterAmbush() {
        Map<String, RoadStatus> changes = new HashMap<>();
        changes.put(TestMaps.key("School", "Stadium"), RoadStatus.BLOCKED);
        Graph city = TestMaps.copyCity(changes);
        RouteResult route = RoutePlanner.planViaSupply(city, "School", "Police", "Stadium");
        TestUtils.checkEquals("after ambush: School -> Police -> Stadium goes through Highway",
                List.of("School", "Highway", "Police", "Highway", "Stadium"), route.getNodeIds());
        TestUtils.checkEquals("after ambush: 5 + 0 + 0 + 2 = 7 zombies", 7, route.getEstimatedZombies());
    }

    // Use case: tính route ghé Store → đi theo route → nhặt đồ ở Store đúng một lần
    private static void missionRouteAndPickup() {
        LootMap loot = ItemSpawner.spawn(42L);
        Inventory inventory = Inventory.starterKit();
        RouteResult route = RoutePlanner.planViaSupply(SampleMaps.createCity(), "Hospital", "Store", "School");
        TestUtils.check("planning a supply route does not pick up items", !loot.isCollected("Store"));

        for (String location : route.getNodeIds()) {
            if (location.equals("Store")) {
                for (Item item : loot.collect(location)) {
                    inventory.add(item);
                }
            }
        }
        TestUtils.check("walking the route picks up Store ammo (12 + at least 10)",
                inventory.count(ItemType.AMMO) >= 22);
        TestUtils.check("Store can only be collected once", loot.collect("Store").isEmpty());
    }
}
