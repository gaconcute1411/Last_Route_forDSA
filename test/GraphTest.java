import graph.BFS;
import graph.Graph;
import graph.RouteObjective;
import graph.RoutePlanner;
import graph.RouteResult;
import graph.RouteStrategy;
import graph.SampleMaps;
import model.Edge;
import model.Road;
import model.RoadStatus;

import java.util.List;

/** Test cho D-02 (Road dùng chung, updateRoad, version) và các lỗi audit G1–G4 của Graph. */
public final class GraphTest {

    private GraphTest() {
    }

    public static void run() {
        System.out.println("GraphTest");
        sharedRoad();
        updateRoadBothWays();
        versionCountsRealChanges();
        updateRoadRejectsBadInput();
        duplicateNodeRejected();
        neighborsAreReadOnly();
        badRoadsRejected();
        roadList();
        rescueDemoMap();
        plannerSeesRealZombies();
    }

    // Hai chiều của một road phải là cùng một object Road
    private static void sharedRoad() {
        Graph city = SampleMaps.createCity();
        Edge forward = findEdge(city, "Hospital", "Factory");
        Edge backward = findEdge(city, "Factory", "Hospital");
        TestUtils.check("both directions share one Road object", forward.getRoad() == backward.getRoad());
        TestUtils.check("getRoad works in both directions",
                city.getRoad("Hospital", "Factory") == city.getRoad("Factory", "Hospital"));
        TestUtils.check("getRoad returns null for unconnected nodes", city.getRoad("Hospital", "Bunker") == null);
        TestUtils.check("getRoad returns null for unknown node", city.getRoad("Mars", "Hospital") == null);
        TestUtils.checkEquals("default zombies DANGEROUS = 2", 2, city.getRoad("Hospital", "Store").getZombieCount());
        TestUtils.checkEquals("default zombies INFESTED = 5", 5, city.getRoad("Highway", "School").getZombieCount());
    }

    private static void updateRoadBothWays() {
        Graph city = SampleMaps.createCity();
        city.updateRoad("Stadium", "School", RoadStatus.BLOCKED, 0);
        TestUtils.checkEquals("update from one side is seen from School",
                RoadStatus.BLOCKED, findEdge(city, "School", "Stadium").getStatus());
        TestUtils.checkEquals("update from one side is seen from Stadium",
                RoadStatus.BLOCKED, findEdge(city, "Stadium", "School").getStatus());

        city.updateRoad("School", "Highway", RoadStatus.INFESTED, 9);
        TestUtils.checkEquals("zombie count is shared", 9, findEdge(city, "Highway", "School").getZombieCount());

        // BFS phải thấy road mới bị chặn: không còn đi School -> Stadium trực tiếp
        List<String> route = TestMaps.names(BFS.findRoute(city, "School", "Stadium", RouteStrategy.EMERGENCY));
        TestUtils.checkEquals("BFS avoids the newly BLOCKED road",
                List.of("School", "Highway", "Stadium"), route);
    }

    private static void versionCountsRealChanges() {
        Graph city = SampleMaps.createCity();
        TestUtils.checkEquals("new graph has version 0", 0L, city.getVersion());
        city.updateRoad("Hospital", "Store", RoadStatus.INFESTED, 5);
        TestUtils.checkEquals("real change increases version by 1", 1L, city.getVersion());
        city.updateRoad("Store", "Hospital", RoadStatus.INFESTED, 5);
        TestUtils.checkEquals("same data does not increase version", 1L, city.getVersion());
        city.updateRoad("Store", "Hospital", RoadStatus.INFESTED, 0);
        TestUtils.checkEquals("zombie-only change increases version", 2L, city.getVersion());
    }

    private static void updateRoadRejectsBadInput() {
        Graph city = SampleMaps.createCity();
        TestUtils.check("updateRoad on missing road throws",
                throwsIllegalArgument(() -> city.updateRoad("Hospital", "Bunker", RoadStatus.SAFE, 0)));
        TestUtils.check("updateRoad with negative zombies throws",
                throwsIllegalArgument(() -> city.updateRoad("Hospital", "Store", RoadStatus.SAFE, -1)));
        TestUtils.check("updateRoad with null status throws",
                throwsIllegalArgument(() -> city.updateRoad("Hospital", "Store", null, 0)));
        TestUtils.checkEquals("failed updates do not change version", 0L, city.getVersion());
        TestUtils.checkEquals("failed updates do not change road",
                RoadStatus.DANGEROUS, city.getRoad("Hospital", "Store").getStatus());
    }

    // G1: thêm trùng tên không được xóa road cũ
    private static void duplicateNodeRejected() {
        Graph city = SampleMaps.createCity();
        TestUtils.check("G1: duplicate addNode throws", throwsIllegalArgument(() -> city.addNode("Hospital")));
        TestUtils.checkEquals("G1: Hospital keeps its 3 roads", 3, city.getNeighbors("Hospital").size());
        TestUtils.check("blank node name throws", throwsIllegalArgument(() -> city.addNode(" ")));
        TestUtils.check("null node name throws", throwsIllegalArgument(() -> city.addNode(null)));
    }

    // G2: không sửa được Graph qua list/set trả ra
    private static void neighborsAreReadOnly() {
        Graph city = SampleMaps.createCity();
        TestUtils.check("G2: getNeighbors is read-only",
                throwsUnsupported(() -> city.getNeighbors("Hospital").clear()));
        TestUtils.check("G2: getNodeNames is read-only",
                throwsUnsupported(() -> city.getNodeNames().remove("Store")));
        TestUtils.check("G2: getRoads is read-only", throwsUnsupported(() -> city.getRoads().clear()));
        TestUtils.check("getNeighbors of unknown node is still null", city.getNeighbors("Mars") == null);
    }

    // G3 + G4: road trùng, tự nối, dữ liệu sai
    private static void badRoadsRejected() {
        Graph g = new Graph();
        g.addNode("A");
        g.addNode("B");
        g.addRoad("A", "B", RoadStatus.SAFE, 1);
        TestUtils.check("G3: duplicate road throws",
                throwsIllegalArgument(() -> g.addRoad("A", "B", RoadStatus.BLOCKED, 1)));
        TestUtils.check("G3: duplicate road in reverse direction throws",
                throwsIllegalArgument(() -> g.addRoad("B", "A", RoadStatus.SAFE, 1)));
        TestUtils.check("G3: self-loop throws", throwsIllegalArgument(() -> g.addRoad("A", "A", RoadStatus.SAFE, 1)));
        TestUtils.checkEquals("G3: rejected roads add no edges", 1, g.getNeighbors("A").size());

        g.addNode("C");
        TestUtils.check("G4: null status throws", throwsIllegalArgument(() -> g.addRoad("A", "C", null, 1)));
        TestUtils.check("G4: negative distance throws",
                throwsIllegalArgument(() -> g.addRoad("A", "C", RoadStatus.SAFE, -1)));
        TestUtils.check("G4: negative zombies throws",
                throwsIllegalArgument(() -> g.addRoad("A", "C", RoadStatus.SAFE, 1, -3)));
        TestUtils.check("G4: negative survivor count throws",
                throwsIllegalArgument(() -> g.getNode("A").setSurvivorCount(-1)));
        TestUtils.check("unknown node throws", throwsIllegalArgument(() -> g.addRoad("A", "Z", RoadStatus.SAFE, 1)));
    }

    private static void roadList() {
        Graph city = SampleMaps.createCity();
        List<Road> roads = city.getRoads();
        TestUtils.checkEquals("sample map has 22 Road objects", 22, roads.size());
        TestUtils.check("roads keep addRoad order", roads.get(0).connects("Factory", "Hospital"));
    }

    private static void rescueDemoMap() {
        Graph demo = SampleMaps.createRescueDemo();
        TestUtils.checkEquals("rescue demo has 13 locations", 13, demo.getNodeNames().size());
        TestUtils.checkEquals("rescue demo has 22 roads", 22, demo.getRoads().size());
        TestUtils.checkEquals("rescue demo School-Highway is DANGEROUS",
                RoadStatus.DANGEROUS, demo.getRoad("School", "Highway").getStatus());
        int survivors = 0;
        for (String name : demo.getNodeNames()) {
            survivors += demo.getNode(name).getSurvivorCount();
        }
        TestUtils.checkEquals("rescue demo has exactly 1 survivor", 1, survivors);
        TestUtils.checkEquals("the survivor is at School", 1, demo.getNode("School").getSurvivorCount());
        TestUtils.checkEquals("createCity is untouched by the demo",
                RoadStatus.INFESTED, SampleMaps.createCity().getRoad("School", "Highway").getStatus());
    }

    // RoutePlanner phải dùng zombie thật trên Road và version thật của Graph
    private static void plannerSeesRealZombies() {
        Graph city = SampleMaps.createCity();
        RouteResult before = RoutePlanner.plan(city, "Hospital", "Store", RouteObjective.FEWEST_EDGES);
        TestUtils.checkEquals("Hospital-Store costs 2 zombies by default", 2, before.getEstimatedZombies());
        city.updateRoad("Hospital", "Store", RoadStatus.DANGEROUS, 7);
        RouteResult after = RoutePlanner.plan(city, "Hospital", "Store", RouteObjective.FEWEST_EDGES);
        TestUtils.checkEquals("planner reads the real zombie count", 7, after.getEstimatedZombies());
        TestUtils.checkEquals("route remembers graph version", 1L, after.getGraphVersion());
    }

    private static Edge findEdge(Graph graph, String from, String to) {
        for (Edge edge : graph.getNeighbors(from)) {
            if (edge.getDestination().getName().equals(to)) {
                return edge;
            }
        }
        throw new IllegalStateException("Không có edge " + from + " -> " + to);
    }

    private static boolean throwsIllegalArgument(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static boolean throwsUnsupported(Runnable action) {
        try {
            action.run();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }
}
