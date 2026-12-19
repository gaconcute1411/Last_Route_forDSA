package graph;

import model.Edge;
import model.Node;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tìm route từ A tới B theo một {@link RouteObjective}.
 *
 * <ul>
 *   <li>{@code FEWEST_EDGES}: dùng lại {@link BFS} (chiến lược EMERGENCY = mọi road trừ BLOCKED).
 *       Thời gian O(V + E).</li>
 *   <li>{@code LOWEST_ZOMBIES}: DFS quay lui liệt kê các đường đi đơn (không lặp node) và giữ
 *       route tốt nhất. Có cắt nhánh nhưng trường hợp xấu nhất vẫn là hàm mũ (cỡ O(V!)),
 *       nên chỉ hợp với bản đồ nhỏ; bản đồ lớn nên dùng Dijkstra O((V + E) log V).</li>
 * </ul>
 *
 * <p>Class chỉ ĐỌC Graph: không sửa road, không đổi vị trí player hay GameState.
 */
public final class RoutePlanner {

    /**
     * Số bước DFS tối đa cho LOWEST_ZOMBIES. Vượt quá thì dừng và trả route tốt nhất
     * đã thấy với {@code searchComplete = false}. Bản đồ mẫu chỉ cần dưới 1.000 bước.
     */
    public static final int MAX_EXPLORED = 100_000;

    private RoutePlanner() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Tìm route tốt nhất từ {@code from} tới {@code to}.
     *
     * @return route tìm được, hoặc {@link RouteResult#notFound()} nếu không có đường
     *         (hoặc graph/tên địa điểm không hợp lệ)
     * @throws IllegalArgumentException nếu {@code objective} là null
     */
    public static RouteResult plan(Graph graph, String from, String to, RouteObjective objective) {
        if (objective == null) {
            throw new IllegalArgumentException("objective không được null");
        }
        if (graph == null || from == null || to == null
                || graph.getNode(from) == null || graph.getNode(to) == null) {
            return RouteResult.notFound();
        }
        if (objective == RouteObjective.FEWEST_EDGES) {
            return planFewestEdges(graph, from, to);
        }
        return planLowestZombies(graph, from, to);
    }

    /**
     * Tìm route ít zombie nhất từ {@code from} tới {@code to}, BẮT BUỘC ghé {@code supply} để lấy đồ.
     *
     * <p>Ý tưởng: chia thành hai chặng độc lập (from → supply và supply → to), tìm route tốt nhất
     * cho từng chặng rồi ghép lại. Tổng zombie = zombie chặng 1 + zombie chặng 2, nên mỗi chặng
     * nhỏ nhất thì tổng cũng nhỏ nhất.
     *
     * <p>Hai chặng được phép đi lại cùng một nơi. Road đi hai lần thì zombie và distance tính hai lần.
     * Hàm chỉ tính đường: không nhặt đồ, không di chuyển player. Không muốn ghé đâu thì dùng {@link #plan}.
     *
     * <p>Độ phức tạp: hai lần DFS quay lui, xấu nhất vẫn là hàm mũ như LOWEST_ZOMBIES.
     *
     * @return route đã ghép, hoặc kết quả {@code reachable = false} nếu một trong hai chặng không có đường
     *         (hoặc graph/tên địa điểm không hợp lệ)
     */
    public static RouteResult planViaSupply(Graph graph, String from, String supply, String to) {
        RouteResult toSupply = plan(graph, from, supply, RouteObjective.LOWEST_ZOMBIES);
        RouteResult toTarget = plan(graph, supply, to, RouteObjective.LOWEST_ZOMBIES);
        boolean complete = toSupply.isSearchComplete() && toTarget.isSearchComplete();
        if (!toSupply.isReachable() || !toTarget.isReachable()) {
            return RouteResult.notFound(complete);
        }

        List<String> joined = new ArrayList<>(toSupply.getNodeIds());
        List<String> secondLeg = toTarget.getNodeIds();
        // Bắt đầu từ 1: supply đã là node cuối của chặng 1, không thêm lần nữa
        for (int i = 1; i < secondLeg.size(); i++) {
            joined.add(secondLeg.get(i));
        }
        return RouteEvaluator.evaluate(graph, joined, complete);
    }

    // ===================== FEWEST_EDGES: BFS =====================

    private static RouteResult planFewestEdges(Graph graph, String from, String to) {
        List<Node> route = BFS.findRoute(graph, from, to, RouteStrategy.EMERGENCY);
        List<String> nodeIds = new ArrayList<>();
        for (Node node : route) {
            nodeIds.add(node.getName());
        }
        return RouteEvaluator.evaluate(graph, nodeIds, true);
    }

    // ===================== LOWEST_ZOMBIES: DFS quay lui =====================

    /** Gom toàn bộ trạng thái của một lần tìm kiếm, để hàm đệ quy không cần quá nhiều tham số. */
    private static class Search {
        final Graph graph;
        final String target;
        final List<String> path = new ArrayList<>();   // đường đang đi thử
        final Set<String> onPath = new HashSet<>();    // tra nhanh O(1): node đã nằm trên path chưa
        List<String> bestPath = null;                  // route tốt nhất đã thấy (null = chưa có)
        int bestZombies = 0;
        int explored = 0;                              // số bước đã thăm
        boolean stoppedEarly = false;                  // true nếu chạm MAX_EXPLORED
        final SearchTrace.Recorder recorder;           // null = không ghi bước (chạy bình thường)

        Search(Graph graph, String target, SearchTrace.Recorder recorder) {
            this.graph = graph;
            this.target = target;
            this.recorder = recorder;
        }

        // Ghi một bước với container = path hiện tại (chính là stack của DFS, đáy ở chỉ số 0)
        void record(SearchStep.Kind kind, String node) {
            if (recorder != null) {
                if (kind == SearchStep.Kind.VISIT) {
                    recorder.markVisited(node);
                }
                recorder.record(kind, node, path);
            }
        }
    }

    private static RouteResult planLowestZombies(Graph graph, String from, String to) {
        return planLowestZombies(graph, from, to, null);
    }

    /**
     * DFS quay lui tìm route ít zombie nhất; {@code recorder} khác null thì ghi lại các bước
     * VISIT (push), BACKTRACK (pop) và FOUND (cuối cùng). Dùng chung cho {@link #plan} và
     * {@link DFS#traceLowestZombies}, để mô phỏng chạy ĐÚNG thuật toán của game.
     * Tên địa điểm phải hợp lệ (hàm gọi đã kiểm tra).
     */
    static RouteResult planLowestZombies(Graph graph, String from, String to, SearchTrace.Recorder recorder) {
        Search search = new Search(graph, to, recorder);
        search.path.add(from);
        search.onPath.add(from);
        search.record(SearchStep.Kind.VISIT, from);
        backtrack(search, from, 0);

        boolean complete = !search.stoppedEarly;
        RouteResult result = RouteResult.notFound(complete);
        if (search.bestPath != null) {
            result = RouteEvaluator.evaluate(graph, search.bestPath, complete);
        }
        String found = search.bestPath == null ? null : to;
        if (recorder != null) {
            recorder.record(SearchStep.Kind.FOUND, found, result.getNodeIds());
        }
        return result;
    }

    /**
     * Bước đệ quy của DFS quay lui.
     *
     * <ol>
     *   <li>Tới đích: so với route tốt nhất, giữ cái tốt hơn.</li>
     *   <li>Chưa tới: thử từng road đi ra. Bỏ qua road BLOCKED, node đã có trên path,
     *       và nhánh đã nhiều zombie hơn route tốt nhất (CẮT NHÁNH).</li>
     *   <li>Đi thử: thêm node vào path → đệ quy → xóa node khỏi path (QUAY LUI).</li>
     * </ol>
     *
     * Cắt nhánh đúng vì số zombie trên mỗi road luôn {@code >= 0}: đi tiếp không bao giờ giảm.
     * Phải dùng {@code >} chứ không phải {@code >=}: nhánh BẰNG zombie vẫn có thể ít road hơn.
     */
    private static void backtrack(Search search, String current, int zombiesSoFar) {
        if (search.explored >= MAX_EXPLORED) {
            search.stoppedEarly = true;
            return;
        }
        search.explored++;

        if (current.equals(search.target)) {
            if (isBetter(search.path, zombiesSoFar, search.bestPath, search.bestZombies)) {
                search.bestPath = new ArrayList<>(search.path);
                search.bestZombies = zombiesSoFar;
            }
            return;
        }

        for (Edge edge : search.graph.getNeighbors(current)) {
            String next = edge.getDestination().getName();
            if (!edge.getStatus().isPassable() || search.onPath.contains(next)) {
                continue;
            }
            int newZombies = zombiesSoFar + RouteEvaluator.zombiesOn(edge);
            if (search.bestPath != null && newZombies > search.bestZombies) {
                continue; // cắt nhánh: chắc chắn không tốt hơn route đã có
            }

            search.path.add(next);
            search.onPath.add(next);
            search.record(SearchStep.Kind.VISIT, next);
            backtrack(search, next, newZombies);
            search.path.remove(search.path.size() - 1); // quay lui
            search.onPath.remove(next);
            search.record(SearchStep.Kind.BACKTRACK, next);

            if (search.stoppedEarly) {
                return;
            }
        }
    }

    /**
     * Route ứng viên có tốt hơn route tốt nhất hiện tại không. Luật so sánh:
     * ít zombie hơn → ít road hơn → so lần lượt từng tên địa điểm theo thứ tự chữ cái.
     */
    private static boolean isBetter(List<String> candidate, int candidateZombies,
                                    List<String> best, int bestZombies) {
        if (best == null) {
            return true;
        }
        if (candidateZombies != bestZombies) {
            return candidateZombies < bestZombies;
        }
        if (candidate.size() != best.size()) {
            return candidate.size() < best.size();
        }
        for (int i = 0; i < candidate.size(); i++) {
            int compare = candidate.get(i).compareTo(best.get(i));
            if (compare != 0) {
                return compare < 0;
            }
        }
        return false; // giống hệt nhau
    }
}
