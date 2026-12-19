package graph;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Toàn bộ các bước của một lần chạy thuật toán + kết quả cuối (L-07). Chỉ đọc.
 *
 * <p>Tạo bằng các hàm {@code trace} của {@link BFS}, {@link DFS} và {@link RescueOrderPlanner}.
 * Bộ nhớ O(S * V): S bước, mỗi bước chụp lại container và tập đã thăm (V node).
 * Chỉ dùng cho bản đồ nhỏ của game để mô phỏng.
 */
public final class SearchTrace {

    private final List<SearchStep> steps;
    private final RouteResult result;

    SearchTrace(List<SearchStep> steps, RouteResult result) {
        this.steps = List.copyOf(steps);
        this.result = result;
    }

    /** Các bước theo thứ tự chạy, chỉ đọc. */
    public List<SearchStep> getSteps() {
        return steps;
    }

    /** Route tìm được; {@code null} với trace không tìm đường (thành phần liên thông, sắp xếp). */
    public RouteResult getResult() {
        return result;
    }

    /**
     * Ghi các bước trong lúc thuật toán chạy. Package-private: chỉ các thuật toán trong {@code graph} dùng.
     * Thuật toán nào không cần trace thì truyền {@code null} thay cho recorder.
     */
    static final class Recorder {
        private final List<SearchStep> steps = new ArrayList<>();
        private final List<String> visited = new ArrayList<>();

        /** Ghi thêm một node vào danh sách đã thăm (không tạo bước); đã có thì bỏ qua. O(V). */
        void markVisited(String node) {
            if (!visited.contains(node)) {
                visited.add(node);
            }
        }

        /** Chụp lại trạng thái hiện tại thành một bước. */
        void record(SearchStep.Kind kind, String node, Collection<String> container) {
            steps.add(new SearchStep(kind, node, new ArrayList<>(container), visited));
        }

        SearchTrace build(RouteResult result) {
            return new SearchTrace(steps, result);
        }
    }
}
