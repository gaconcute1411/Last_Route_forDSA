package model;

/**
 * Một chiều đi của road: "từ node đang xét, đi tới {@code destination}".
 *
 * <p>Edge không tự lưu status/distance mà đọc từ {@link Road} dùng chung. Hai chiều của
 * cùng một road là hai Edge khác nhau nhưng trỏ vào cùng một Road, nên luôn đồng bộ.
 */
public class Edge {
    private final Node destination;
    private final Road road;

    /**
     * Edge thuộc một road của Graph.
     *
     * @throws IllegalArgumentException nếu tham số null
     */
    public Edge(Node destination, Road road) {
        if (destination == null || road == null) {
            throw new IllegalArgumentException("destination và road không được null");
        }
        this.destination = destination;
        this.road = road;
    }

    /**
     * Edge lẻ, không thuộc Graph nào (giữ để code/test cũ vẫn chạy).
     * Số zombie lấy mặc định theo status, xem {@link RoadStatus#defaultZombieCount()}.
     */
    public Edge(Node destination, RoadStatus status, int distance) {
        this(destination, new Road(destination, destination, status, distance,
                defaultZombies(status)));
    }

    // Tách hàm để kiểm tra null trước khi gọi status.defaultZombieCount()
    private static int defaultZombies(RoadStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("status không được null");
        }
        return status.defaultZombieCount();
    }

    public Node getDestination() {
        return destination;
    }

    /** Road dùng chung mà Edge này thuộc về. */
    public Road getRoad() {
        return road;
    }

    public RoadStatus getStatus() {
        return road.getStatus();
    }

    public int getDistance() {
        return road.getDistance();
    }

    public int getZombieCount() {
        return road.getZombieCount();
    }

    @Override
    public String toString() {
        return "--" + getStatus() + "(" + getDistance() + ")--> " + destination;
    }
}
