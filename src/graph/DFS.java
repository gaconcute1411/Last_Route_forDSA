package graph;

import model.Edge;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Duyệt đồ thị theo chiều sâu (Depth-First Search) bằng đệ quy.
 *
 * <p>Quy tắc đi đường: chỉ bỏ qua road {@code BLOCKED}; road INFESTED vẫn đi được
 * (có thể gặp combat) nên vẫn tính là "tới được".
 *
 * <p>Class chỉ ĐỌC Graph, không sửa trạng thái road hay vị trí player.
 *
 * <p>Độ phức tạp: mỗi node được thăm đúng 1 lần, mỗi cạnh được xét đúng 1 lần
 * theo mỗi chiều → thời gian O(V + E), bộ nhớ O(V) (tập visited + stack đệ quy).
 *
 * <p>Giới hạn: độ sâu đệ quy bằng độ dài nhánh DFS dài nhất. Với stack mặc định của JVM,
 * đồ thị dạng chuỗi khoảng 10.000 node sẽ gây {@code StackOverflowError}. Bản đồ game
 * chỉ vài chục node nên chấp nhận được; đồ thị lớn hơn thì đổi sang DFS dùng
 * {@code ArrayDeque} làm stack tường minh.
 */
public class DFS {

    private DFS() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Trả về tập các địa điểm đi tới được từ {@code from} (gồm cả chính {@code from}).
     * Thứ tự phần tử là thứ tự DFS thăm, ổn định giữa các lần chạy.
     * Trả tập rỗng nếu {@code from} không tồn tại.
     */
    public static Set<String> reachableNodes(Graph graph, String from) {
        Set<String> visited = new LinkedHashSet<>();
        if (graph == null || from == null || graph.getNode(from) == null) {
            return Collections.unmodifiableSet(visited);
        }
        visit(graph, from, visited);
        return Collections.unmodifiableSet(visited);
    }

    /** {@code true} nếu có đường (không qua road BLOCKED) từ {@code from} tới {@code to}. */
    public static boolean isReachable(Graph graph, String from, String to) {
        if (graph == null || to == null || graph.getNode(to) == null) {
            return false;
        }
        return reachableNodes(graph, from).contains(to);
    }

    /**
     * Ghi lại từng bước của DFS quay lui tìm route ít zombie nhất (cùng thuật toán với
     * {@code RoutePlanner} LOWEST_ZOMBIES): VISIT khi push node vào stack, BACKTRACK khi pop,
     * FOUND ở cuối với container = route tốt nhất. Xấu nhất là hàm mũ, chỉ dùng cho bản đồ nhỏ.
     *
     * @return trace; {@code getResult()} giống hệt {@code RoutePlanner.plan(..., LOWEST_ZOMBIES)}
     */
    public static SearchTrace traceLowestZombies(Graph graph, String from, String to) {
        SearchTrace.Recorder recorder = new SearchTrace.Recorder();
        if (graph == null || from == null || to == null
                || graph.getNode(from) == null || graph.getNode(to) == null) {
            recorder.record(SearchStep.Kind.FOUND, null, List.of());
            return recorder.build(RouteResult.notFound());
        }
        RouteResult result = RoutePlanner.planLowestZombies(graph, from, to, recorder);
        return recorder.build(result);
    }

    /** Bước đệ quy: đánh dấu node hiện tại rồi đi sâu vào từng hàng xóm chưa thăm. */
    private static void visit(Graph graph, String current, Set<String> visited) {
        visited.add(current);
        for (Edge edge : graph.getNeighbors(current)) {
            if (!edge.getStatus().isPassable()) {
                continue; // road BLOCKED: không đi được
            }
            String next = edge.getDestination().getName();
            if (!visited.contains(next)) {
                visit(graph, next, visited);
            }
        }
    }
}
