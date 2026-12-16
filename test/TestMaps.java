import graph.Graph;
import graph.SampleMaps;
import model.Edge;
import model.Node;
import model.RoadStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Hàm dùng chung cho các test: dựng bản đồ, đổi route sang tên, liệt kê mọi đường đi. */
public final class TestMaps {

    private TestMaps() {
    }

    /** Đổi route dạng Node sang danh sách tên. */
    public static List<String> names(List<Node> route) {
        List<String> out = new ArrayList<>();
        for (Node n : route) {
            out.add(n.getName());
        }
        return out;
    }

    /** Khóa không phân biệt chiều cho một road hai chiều, ví dụ key("B","A") = "A|B". */
    public static String key(String a, String b) {
        return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
    }

    /**
     * Bản sao createCity(), road nào có trong overrides thì dùng status mới.
     * Dùng để mô phỏng "đường đổi trạng thái" khi Graph chưa có updateRoad (task D-02).
     */
    public static Graph copyCity(Map<String, RoadStatus> overrides) {
        Graph src = SampleMaps.createCity();
        Graph out = new Graph();
        for (String name : src.getNodeNames()) {
            Node node = src.getNode(name);
            out.addNode(name, node.getX(), node.getY()).setSurvivorCount(node.getSurvivorCount());
        }
        for (String from : src.getNodeNames()) {
            for (Edge e : src.getNeighbors(from)) {
                String to = e.getDestination().getName();
                if (from.compareTo(to) < 0) { // mỗi road chỉ thêm một lần
                    RoadStatus status = overrides.getOrDefault(key(from, to), e.getStatus());
                    out.addRoad(from, to, status, e.getDistance());
                }
            }
        }
        return out;
    }

    /**
     * Liệt kê TẤT CẢ đường đi đơn từ from tới to, chỉ đi road có status trong {@code allowed}.
     * Không cắt nhánh: chậm nhưng chắc đúng, dùng làm "đáp án" (oracle) cho test.
     */
    public static List<List<String>> allSimplePaths(Graph g, String from, String to, Set<RoadStatus> allowed) {
        List<List<String>> result = new ArrayList<>();
        List<String> path = new ArrayList<>();
        path.add(from);
        collect(g, from, to, allowed, path, result);
        return result;
    }

    private static void collect(Graph g, String current, String to, Set<RoadStatus> allowed,
                                List<String> path, List<List<String>> result) {
        if (current.equals(to)) {
            result.add(new ArrayList<>(path));
            return;
        }
        for (Edge e : g.getNeighbors(current)) {
            String next = e.getDestination().getName();
            if (allowed.contains(e.getStatus()) && !path.contains(next)) {
                path.add(next);
                collect(g, next, to, allowed, path, result);
                path.remove(path.size() - 1);
            }
        }
    }

    /** Mô tả toàn bộ Graph thành chuỗi có thứ tự cố định, để so sánh trước/sau. */
    public static String describe(Graph g) {
        Map<String, List<String>> sorted = new TreeMap<>();
        for (String name : g.getNodeNames()) {
            List<String> edges = new ArrayList<>();
            for (Edge e : g.getNeighbors(name)) {
                edges.add(e.toString());
            }
            edges.sort(null);
            sorted.put(name + "(" + g.getNode(name).getSurvivorCount() + ")", edges);
        }
        return sorted.toString();
    }
}
