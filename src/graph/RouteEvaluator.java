package graph;

import model.Edge;
import model.RoadStatus;

import java.util.List;

/**
 * Chấm điểm một route: bao nhiêu zombie, bao xa, bao nhiêu road.
 *
 * <p>Đây là NƠI DUY NHẤT RoutePlanner hỏi số zombie trên một road. Số zombie lấy từ
 * {@code Road} dùng chung (D-02); road tạo không ghi số zombie thì mặc định theo
 * {@link RoadStatus} (SAFE=0, DANGEROUS=2, INFESTED=5), trùng với các hằng số bên dưới.
 *
 * <p>Class chỉ ĐỌC Graph, không sửa gì.
 */
public final class RouteEvaluator {

    /** Số zombie mặc định theo trạng thái road (bằng {@link RoadStatus#defaultZombieCount()}). */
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
        if (!edge.getStatus().isPassable()) {
            throw new IllegalArgumentException("Road BLOCKED không đi được: " + edge);
        }
        return edge.getZombieCount();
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
        return new RouteResult(nodeIds, graph.getVersion(), zombies, distance, searchComplete);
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
}
