package graph;

import model.Edge;
import model.RoadStatus;

import java.util.List;

/**
 * Chấm điểm một route: bao nhiêu zombie, bao xa, bao nhiêu road.
 *
 * <p>Đây là NƠI DUY NHẤT biết số zombie trên một road. Hiện Graph chưa lưu zombie count
 * (task D-02), nên tạm ước lượng theo {@link RoadStatus}. Khi D-02 xong, chỉ cần sửa
 * {@link #zombiesOn} và {@link #currentGraphVersion}.
 *
 * <p>Class chỉ ĐỌC Graph, không sửa gì.
 */
public final class RouteEvaluator {

    /** Số zombie ước lượng theo trạng thái road. */
    public static final int SAFE_ZOMBIES = 0;
    public static final int DANGEROUS_ZOMBIES = 2;
    public static final int INFESTED_ZOMBIES = 5;

    private RouteEvaluator() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Số zombie dự kiến trên một road. Luôn {@code >= 0}: DFS quay lui dựa vào điều này để cắt nhánh.
     *
     * @throws IllegalArgumentException nếu road BLOCKED (road không đi được thì không có "chi phí")
     */
    public static int zombiesOn(Edge edge) {
        switch (edge.getStatus()) {
            case SAFE:
                return SAFE_ZOMBIES;
            case DANGEROUS:
                return DANGEROUS_ZOMBIES;
            case INFESTED:
                return INFESTED_ZOMBIES;
            default:
                throw new IllegalArgumentException("Road BLOCKED không đi được: " + edge);
        }
    }

    /**
     * Tính các chỉ số của một route đã có.
     *
     * <p>Độ phức tạp: O(L * d), L = số node trên route, d = số road tối đa của một node.
     *
     * @param nodeIds        route cần chấm, rỗng nghĩa là không có route
     * @param searchComplete chuyển thẳng vào kết quả (xem {@link RouteResult#isSearchComplete})
     * @throws IllegalArgumentException nếu hai node liền nhau không có road hoặc road bị BLOCKED
     */
    public static RouteResult evaluate(Graph graph, List<String> nodeIds, boolean searchComplete) {
        if (nodeIds.isEmpty()) {
            return RouteResult.notFound(searchComplete);
        }
        int zombies = 0;
        int distance = 0;
        for (int i = 0; i + 1 < nodeIds.size(); i++) {
            Edge edge = findEdge(graph, nodeIds.get(i), nodeIds.get(i + 1));
            if (edge == null) {
                throw new IllegalArgumentException(
                        "Không có road " + nodeIds.get(i) + " - " + nodeIds.get(i + 1));
            }
            zombies += zombiesOn(edge);
            distance += edge.getDistance();
        }
        return new RouteResult(nodeIds, currentGraphVersion(graph), zombies, distance, searchComplete);
    }

    /** Tìm road đi từ {@code from} tới {@code to}; {@code null} nếu không có. */
    public static Edge findEdge(Graph graph, String from, String to) {
        List<Edge> neighbors = graph.getNeighbors(from);
        if (neighbors == null) {
            return null;
        }
        for (Edge edge : neighbors) {
            if (edge.getDestination().getName().equals(to)) {
                return edge;
            }
        }
        return null;
    }

    // Graph chưa có getVersion() (task D-02). Khi có thì đổi thành: return graph.getVersion();
    private static long currentGraphVersion(Graph graph) {
        return 0L;
    }
}
