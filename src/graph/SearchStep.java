package graph;

import java.util.List;

/**
 * Một bước của thuật toán tìm kiếm, dùng để vẽ lại từng bước trên bản đồ (L-07).
 *
 * <p>Mỗi bước lưu một "ảnh chụp" trạng thái lúc đó: hàng đợi (BFS) hoặc ngăn xếp (DFS)
 * và các node đã thăm. Nhờ vậy bảng mô phỏng chỉ cần đọc bước thứ i, không phải chạy lại thuật toán.
 * Đối tượng chỉ đọc.
 */
public final class SearchStep {

    /** Loại bước. */
    public enum Kind {
        /** BFS: node được thêm vào cuối hàng đợi. */
        ENQUEUE,
        /** Node được lấy ra xử lý (BFS: poll; DFS: push vào stack). */
        VISIT,
        /** DFS: rút node khỏi stack, quay lại node trước đó. */
        BACKTRACK,
        /** Thành phần liên thông: bắt đầu một vùng mới từ node này. */
        NEW_COMPONENT,
        /** Sắp xếp: hai phần tử vừa đổi chỗ, node là phần tử được dời lên trước. */
        SWAP,
        /** Kết thúc: tìm thấy đích (hoặc đã xét hết). */
        FOUND
    }

    private final Kind kind;
    private final String node;
    private final List<String> container;
    private final List<String> visited;

    /**
     * @param kind      loại bước
     * @param node      node liên quan, có thể null với bước FOUND khi không có đường
     * @param container Queue (đầu hàng ở chỉ số 0) hoặc Stack (đáy ở chỉ số 0) lúc đó
     * @param visited   các node đã thăm tới lúc đó, theo thứ tự thăm
     */
    public SearchStep(Kind kind, String node, List<String> container, List<String> visited) {
        if (kind == null || container == null || visited == null) {
            throw new IllegalArgumentException("kind, container, visited không được null");
        }
        this.kind = kind;
        this.node = node;
        this.container = List.copyOf(container);
        this.visited = List.copyOf(visited);
    }

    public Kind getKind() {
        return kind;
    }

    public String getNode() {
        return node;
    }

    /** Queue hoặc Stack lúc đó, chỉ đọc. */
    public List<String> getContainer() {
        return container;
    }

    /** Các node đã thăm tới lúc đó (theo thứ tự thăm), chỉ đọc. */
    public List<String> getVisited() {
        return visited;
    }

    @Override
    public String toString() {
        return kind + " " + node + " " + container;
    }
}
