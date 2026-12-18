package graph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Chọn thứ tự đi cứu nhiều survivor ở màn 4 (L-09).
 *
 * <p>Luật ưu tiên: ai còn ít lượt chờ hơn (khẩn hơn) đi trước; bằng nhau thì ai gần hơn
 * (số road ít nhất, tính bằng BFS) đi trước; vẫn bằng thì theo tên.
 *
 * <p>Sắp xếp bằng Insertion Sort tự viết, dạng đổi chỗ hai phần tử kề nhau, để mỗi lần đổi chỗ
 * là một bước vẽ được trên bảng mô phỏng. Chọn Insertion Sort vì danh sách rất ngắn (vài survivor)
 * và thuật toán ổn định.
 *
 * <p>Class chỉ ĐỌC Graph.
 */
public final class RescueOrderPlanner {

    /** Khoảng cách của địa điểm không tới được: xếp cuối cùng. */
    public static final int UNREACHABLE = Integer.MAX_VALUE;

    private RescueOrderPlanner() {
        // class tiện ích, không tạo đối tượng
    }

    /**
     * Thứ tự nên đi cứu.
     *
     * <p>Thời gian: k lần BFS O(k * (V + E)) để tính khoảng cách, cộng Insertion Sort O(k²);
     * k = số survivor. Bộ nhớ O(V + k).
     *
     * @param start               vị trí hiện tại của player
     * @param turnsLeftByLocation địa điểm có survivor → số lượt còn lại trước khi survivor đó gặp nguy
     * @return danh sách địa điểm theo thứ tự cứu, chỉ đọc; rỗng nếu tham số null hoặc start không tồn tại
     * @throws IllegalArgumentException nếu map có số lượt null
     */
    public static List<String> order(Graph graph, String start, Map<String, Integer> turnsLeftByLocation) {
        return sort(graph, start, turnsLeftByLocation, null);
    }

    /**
     * Như {@link #order} nhưng ghi lại từng bước của Insertion Sort:
     * VISIT khi lấy phần tử thứ i ra để chèn, SWAP mỗi lần đổi chỗ (node = phần tử được dời lên trước),
     * FOUND ở cuối. Container của mỗi bước là danh sách lúc đó.
     *
     * @return trace có {@code getResult() == null}
     */
    public static SearchTrace trace(Graph graph, String start, Map<String, Integer> turnsLeftByLocation) {
        SearchTrace.Recorder recorder = new SearchTrace.Recorder();
        List<String> sorted = sort(graph, start, turnsLeftByLocation, recorder);
        recorder.record(SearchStep.Kind.FOUND, null, sorted);
        return recorder.build(null);
    }

    /**
     * Số road ít nhất từ {@code start} tới {@code location} (BFS, mọi road trừ BLOCKED),
     * {@link #UNREACHABLE} nếu không tới được.
     */
    public static int distance(Graph graph, String start, String location) {
        RouteResult route = RoutePlanner.plan(graph, start, location, RouteObjective.FEWEST_EDGES);
        if (!route.isReachable()) {
            return UNREACHABLE;
        }
        return route.getHops();
    }

    // Insertion Sort bằng cách đổi chỗ hai phần tử kề nhau; recorder null thì không ghi bước
    private static List<String> sort(Graph graph, String start, Map<String, Integer> turnsLeft,
                                     SearchTrace.Recorder recorder) {
        List<String> list = new ArrayList<>();
        if (graph == null || start == null || turnsLeft == null || graph.getNode(start) == null) {
            return List.copyOf(list);
        }
        // TreeMap: thứ tự ban đầu theo tên, cố định giữa các lần chạy
        list.addAll(new TreeMap<>(turnsLeft).keySet());
        Map<String, Integer> distances = new HashMap<>();
        for (String location : list) {
            if (turnsLeft.get(location) == null) {
                throw new IllegalArgumentException("Số lượt của " + location + " không được null");
            }
            distances.put(location, distance(graph, start, location));
        }

        // Bất biến: trước mỗi vòng, đoạn [0 .. i-1] đã được sắp xếp
        for (int i = 1; i < list.size(); i++) {
            if (recorder != null) {
                recorder.record(SearchStep.Kind.VISIT, list.get(i), list);
            }
            int position = i;
            while (position > 0 && goesBefore(list.get(position), list.get(position - 1), turnsLeft, distances)) {
                String moved = list.get(position);
                list.set(position, list.get(position - 1));
                list.set(position - 1, moved);
                position--;
                if (recorder != null) {
                    recorder.record(SearchStep.Kind.SWAP, moved, list);
                }
            }
        }
        return List.copyOf(list);
    }

    /** {@code a} có phải đứng TRƯỚC {@code b} không: ít lượt hơn → gần hơn → tên nhỏ hơn. */
    private static boolean goesBefore(String a, String b, Map<String, Integer> turnsLeft,
                                      Map<String, Integer> distances) {
        int turnsA = turnsLeft.get(a);
        int turnsB = turnsLeft.get(b);
        if (turnsA != turnsB) {
            return turnsA < turnsB;
        }
        int distanceA = distances.get(a);
        int distanceB = distances.get(b);
        if (distanceA != distanceB) {
            return distanceA < distanceB;
        }
        return a.compareTo(b) < 0;
    }
}
