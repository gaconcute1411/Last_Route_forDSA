import graph.Graph;
import graph.SampleMaps;
import model.RoadStatus;

/** Test cho các lỗi audit G1–G4 của Graph. */
public final class GraphTest {

    private GraphTest() {
    }

    public static void run() {
        System.out.println("GraphTest");
        duplicateNodeRejected();
        neighborsAreReadOnly();
        badRoadsRejected();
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
        TestUtils.check("G4: negative survivor count throws",
                throwsIllegalArgument(() -> g.getNode("A").setSurvivorCount(-1)));
        TestUtils.check("unknown node throws", throwsIllegalArgument(() -> g.addRoad("A", "Z", RoadStatus.SAFE, 1)));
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
