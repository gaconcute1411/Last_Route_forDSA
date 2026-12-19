package graph;

import model.Edge;
import model.Node;
import model.RoadStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public class BFS {
    /**
     * Tìm route ít road nhất bằng BFS. Thời gian O(V + E), bộ nhớ O(V).
     *
     * @param strategy loại road được phép đi, xem {@link RouteStrategy}
     * @return các địa điểm theo thứ tự đi; rỗng nếu không có đường, graph null hoặc tên không tồn tại
     * @throws IllegalArgumentException nếu {@code strategy} là null
     */
    public static LinkedList<Node> findRoute(Graph graph, String from, String to, RouteStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("strategy không được null");
        }
        LinkedList<Node> route = new LinkedList<>();
        if (graph == null || graph.getNode(from) == null || graph.getNode(to) == null) {
            return route;
        }
        for (String name : search(graph, from, to, strategy, null)) {
            route.add(graph.getNode(name));
        }
        return route;
    }

    /**
     * Chạy BFS giống hệt {@link #findRoute} nhưng ghi lại từng bước để mô phỏng (L-07):
     * ENQUEUE khi một node vào hàng đợi, VISIT khi node được lấy ra, FOUND ở cuối.
     * Container của mỗi bước là hàng đợi lúc đó (đầu hàng ở chỉ số 0).
     *
     * <p>Thời gian O(V + E) cho thuật toán, cộng O(V) để chụp hàng đợi ở mỗi bước → O(V * (V + E)).
     *
     * @return trace; {@code getResult()} là route ít road nhất (không có đường thì {@code isReachable() == false})
     * @throws IllegalArgumentException nếu {@code strategy} là null
     */
    public static SearchTrace trace(Graph graph, String from, String to, RouteStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("strategy không được null");
        }
        SearchTrace.Recorder recorder = new SearchTrace.Recorder();
        if (graph == null || graph.getNode(from) == null || graph.getNode(to) == null) {
            recorder.record(SearchStep.Kind.FOUND, null, List.of());
            return recorder.build(RouteResult.notFound());
        }
        List<String> route = search(graph, from, to, strategy, recorder);
        return recorder.build(RouteEvaluator.evaluate(graph, route, true));
    }

    /**
     * Các bước BFS kinh điển. {@code recorder} null thì không ghi bước nào.
     *
     * @return tên các địa điểm từ {@code from} tới {@code to}; rỗng nếu không tới được
     */
    private static List<String> search(Graph graph, String from, String to, RouteStrategy strategy,
                                       SearchTrace.Recorder recorder) {
        Queue<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        Map<String, String> parent = new HashMap<>(); // node -> node đứng trước nó

        queue.add(from);
        visited.add(from);
        record(recorder, SearchStep.Kind.ENQUEUE, from, queue);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (recorder != null) {
                recorder.markVisited(current);
            }
            record(recorder, SearchStep.Kind.VISIT, current, queue);
            if (current.equals(to)) {
                break;
            }
            for (Edge edge : graph.getNeighbors(current)) {
                String next = edge.getDestination().getName();
                if (!isAllowed(edge.getStatus(), strategy)) {
                    continue; // bỏ qua đường không hợp strategy
                }
                if (visited.contains(next)) {
                    continue; // đã đi qua rồi
                }
                visited.add(next);
                parent.put(next, current);
                queue.add(next);
                record(recorder, SearchStep.Kind.ENQUEUE, next, queue);
            }
        }

        LinkedList<String> route = new LinkedList<>();
        if (visited.contains(to)) {
            // lần ngược từ đích về điểm xuất phát để dựng route
            for (String at = to; at != null; at = parent.get(at)) {
                route.addFirst(at);
            }
        }
        record(recorder, SearchStep.Kind.FOUND, route.isEmpty() ? null : to, queue);
        return new ArrayList<>(route);
    }

    private static void record(SearchTrace.Recorder recorder, SearchStep.Kind kind, String node, Queue<String> queue) {
        if (recorder != null) {
            recorder.record(kind, node, queue);
        }
    }

    private static boolean isAllowed(RoadStatus status, RouteStrategy strategy) {
         switch (strategy) {
            case SAFE:
                return status == RoadStatus.SAFE;
            case DIRECT:
                return status == RoadStatus.SAFE || status == RoadStatus.DANGEROUS;
            case EMERGENCY:
                return status.isPassable();
            default:
                return false;
         }
    }
}
