package graph;

import model.Edge;
import model.Node;
import model.RoadStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Graph {
    // name -> Node
    private final Map<String, Node> nodes = new HashMap<>();
    // name -> list of the roads leaving that node
    private final Map<String, List<Edge>> adjacencyList = new HashMap<>();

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

    public Node addNode(String name, int x, int y) {
        Node node = addNode(name);
        node.setPosition(x, y);
        return node;
    }

    public Node getNode(String name) {
        return nodes.get(name);
    }

    /** Tên mọi địa điểm, chỉ đọc. */
    public Set<String> getNodeNames() {
        return Collections.unmodifiableSet(nodes.keySet());
    }

    /**
     * Đường hai chiều -> thêm một cạnh theo cả hai hướng. O(d).
     *
     * @throws IllegalArgumentException nếu node không tồn tại, from == to, road đã có,
     *         status null hoặc distance âm
     */
    public void addRoad(String from, String to, RoadStatus status, int distance) {
        Node a = nodes.get(from);
        Node b = nodes.get(to);
        if (a == null || b == null) {
            throw new IllegalArgumentException("Unknown node: " + from + " or " + to);
        }
        if (from.equals(to)) {
            throw new IllegalArgumentException("Road không được nối một địa điểm với chính nó: " + from);
        }
        if (hasRoad(from, to)) {
            throw new IllegalArgumentException("Road đã tồn tại: " + from + " - " + to);
        }
        if (status == null) {
            throw new IllegalArgumentException("status không được null");
        }
        if (distance < 0) {
            throw new IllegalArgumentException("distance phải >= 0, nhận được " + distance);
        }
        adjacencyList.get(from).add(new Edge(b, status, distance));
        // Cạnh ngược thuộc về node đích (to), vì đường đi được theo cả hai hướng
        adjacencyList.get(to).add(new Edge(a, status, distance));
    }

    // Đã có cạnh from -> to chưa (road hai chiều nên chỉ cần xét một chiều)
    private boolean hasRoad(String from, String to) {
        for (Edge edge : adjacencyList.get(from)) {
            if (edge.getDestination().getName().equals(to)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Các cạnh đi ra từ một node, chỉ đọc. Trả {@code null} nếu tên không tồn tại.
     */
    public List<Edge> getNeighbors(String name) {
        List<Edge> neighbors = adjacencyList.get(name);
        if (neighbors == null) {
            return null;
        }
        return Collections.unmodifiableList(neighbors);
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
