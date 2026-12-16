package graph;

import model.Edge;
import model.Node;
import model.Road;
import model.RoadStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bản đồ thành phố dạng đồ thị vô hướng, lưu bằng danh sách kề (adjacency list).
 *
 * <p>Mỗi road hai chiều là MỘT {@link Road} dùng chung; danh sách kề của hai đầu mỗi bên
 * giữ một {@link Edge} trỏ vào road đó. Đổi road qua {@link #updateRoad} thì cả hai chiều
 * đều thấy ngay.
 *
 * <p>{@link #getVersion()} tăng 1 mỗi khi một road thực sự đổi. Route tính ở version cũ
 * phải được kiểm tra lại trước khi đi.
 *
 * <p>Bộ nhớ O(V + E). Thêm node O(1); thêm road và tìm road O(d), d = số road của một node.
 */
public class Graph {
    // tên -> Node
    private final Map<String, Node> nodes = new HashMap<>();
    // tên -> danh sách các chiều đi ra từ node đó
    private final Map<String, List<Edge>> adjacencyList = new HashMap<>();
    // mọi road theo thứ tự addRoad, mỗi road xuất hiện đúng một lần
    private final List<Road> roads = new ArrayList<>();
    private long version = 0;

    /**
     * Thêm một địa điểm. O(1).
     *
     * @throws IllegalArgumentException nếu tên null/rỗng hoặc đã tồn tại
     *         (thêm trùng sẽ làm mất các road cũ của node, xem audit G1)
     */
    public Node addNode(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên địa điểm không được rỗng");
        }
        if (nodes.containsKey(name)) {
            throw new IllegalArgumentException("Địa điểm đã tồn tại: " + name);
        }
        Node node = new Node(name);
        nodes.put(name, node);
        adjacencyList.put(name, new ArrayList<>());
        return node;
    }

    /** Thêm địa điểm kèm tọa độ để vẽ bản đồ. Xem {@link #addNode(String)}. */
    public Node addNode(String name, int x, int y) {
        Node node = addNode(name);
        node.setPosition(x, y);
        return node;
    }

    /** Node theo tên, {@code null} nếu không có. O(1). */
    public Node getNode(String name) {
        return nodes.get(name);
    }

    /** Tên mọi địa điểm, chỉ đọc. */
    public Set<String> getNodeNames() {
        return Collections.unmodifiableSet(nodes.keySet());
    }

    /**
     * Thêm road hai chiều, số zombie lấy mặc định theo status
     * ({@link RoadStatus#defaultZombieCount()}).
     */
    public void addRoad(String from, String to, RoadStatus status, int distance) {
        if (status == null) {
            throw new IllegalArgumentException("status không được null");
        }
        addRoad(from, to, status, distance, status.defaultZombieCount());
    }

    /**
     * Thêm road hai chiều: tạo một {@link Road} và hai {@link Edge} cùng trỏ vào nó. O(d).
     *
     * @throws IllegalArgumentException nếu node không tồn tại, from == to, road đã có,
     *         status null, distance hoặc zombieCount âm
     */
    public void addRoad(String from, String to, RoadStatus status, int distance, int zombieCount) {
        Node a = nodes.get(from);
        Node b = nodes.get(to);
        if (a == null || b == null) {
            throw new IllegalArgumentException("Unknown node: " + from + " or " + to);
        }
        if (from.equals(to)) {
            throw new IllegalArgumentException("Road không được nối một địa điểm với chính nó: " + from);
        }
        if (getRoad(from, to) != null) {
            throw new IllegalArgumentException("Road đã tồn tại: " + from + " - " + to);
        }
        Road road = new Road(a, b, status, distance, zombieCount);
        roads.add(road);
        adjacencyList.get(from).add(new Edge(b, road));
        // Chiều ngược thuộc về node đích, cùng trỏ vào một road
        adjacencyList.get(to).add(new Edge(a, road));
    }

    /**
     * Các chiều đi ra từ một node, chỉ đọc. Trả {@code null} nếu tên không tồn tại
     * (giữ hành vi cũ, nên kiểm tra {@code getNode(name) != null} trước).
     */
    public List<Edge> getNeighbors(String name) {
        List<Edge> neighbors = adjacencyList.get(name);
        if (neighbors == null) {
            return null;
        }
        return Collections.unmodifiableList(neighbors);
    }

    /**
     * Road nối hai địa điểm (không phân biệt chiều), {@code null} nếu không có. O(d).
     */
    public Road getRoad(String from, String to) {
        List<Edge> neighbors = adjacencyList.get(from);
        if (neighbors == null) {
            return null;
        }
        for (Edge edge : neighbors) {
            if (edge.getDestination().getName().equals(to)) {
                return edge.getRoad();
            }
        }
        return null;
    }

    /** Mọi road theo thứ tự thêm vào, mỗi road một lần, chỉ đọc. */
    public List<Road> getRoads() {
        return Collections.unmodifiableList(roads);
    }

    /**
     * Đổi status + số zombie của road, áp dụng cho cả hai chiều cùng lúc (vì road dùng chung).
     * Version chỉ tăng khi dữ liệu thực sự đổi. O(d).
     *
     * @throws IllegalArgumentException nếu không có road, status null hoặc zombieCount âm
     */
    public void updateRoad(String from, String to, RoadStatus status, int zombieCount) {
        Road road = getRoad(from, to);
        if (road == null) {
            throw new IllegalArgumentException("Không có road " + from + " - " + to);
        }
        if (road.update(status, zombieCount)) {
            version++;
        }
    }

    /** Số lần road đã thay đổi kể từ khi tạo Graph. */
    public long getVersion() {
        return version;
    }

    public void printMap() {
        for (String name : adjacencyList.keySet()) {
            System.out.println(name);
            for (Edge e : adjacencyList.get(name)) {
                System.out.println("  " + e);
            }
        }
    }
}
