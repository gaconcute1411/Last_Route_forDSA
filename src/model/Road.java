package model;

/**
 * Một con đường HAI CHIỀU giữa hai địa điểm.
 *
 * <p>Mỗi road chỉ có MỘT object {@code Road}; hai {@link Edge} (A→B và B→A) cùng trỏ vào nó.
 * Vì vậy đổi trạng thái road một lần thì cả hai chiều đều thấy ngay, không thể lệch nhau.
 *
 * <p>Road lưu: hai đầu mút, độ dài, {@link RoadStatus} và số zombie ({@code >= 0}).
 * Độ dài và hai đầu mút không đổi; status và số zombie đổi được qua {@link #update}.
 *
 * <p><b>Quy ước:</b> chỉ {@code Graph.updateRoad(...)} được gọi {@link #update}, để Graph
 * tăng version đúng một lần cho mỗi thay đổi. Module khác chỉ đọc.
 */
public class Road {

    private final Node endpointA;
    private final Node endpointB;
    private final int distance;
    private RoadStatus status;
    private int zombieCount;

    /**
     * @param endpointA   một đầu road
     * @param endpointB   đầu còn lại
     * @param status      trạng thái ban đầu
     * @param distance    độ dài, {@code >= 0}
     * @param zombieCount số zombie ban đầu, {@code >= 0}
     * @throws IllegalArgumentException nếu tham số null hoặc âm
     */
    public Road(Node endpointA, Node endpointB, RoadStatus status, int distance, int zombieCount) {
        if (endpointA == null || endpointB == null) {
            throw new IllegalArgumentException("Hai đầu road không được null");
        }
        if (distance < 0) {
            throw new IllegalArgumentException("distance phải >= 0, nhận được " + distance);
        }
        this.endpointA = endpointA;
        this.endpointB = endpointB;
        this.distance = distance;
        checkState(status, zombieCount);
        this.status = status;
        this.zombieCount = zombieCount;
    }

    public Node getEndpointA() {
        return endpointA;
    }

    public Node getEndpointB() {
        return endpointB;
    }

    public int getDistance() {
        return distance;
    }

    public RoadStatus getStatus() {
        return status;
    }

    public int getZombieCount() {
        return zombieCount;
    }

    /** {@code true} nếu road nối đúng hai địa điểm này (không phân biệt chiều). */
    public boolean connects(String nameA, String nameB) {
        String a = endpointA.getName();
        String b = endpointB.getName();
        return (a.equals(nameA) && b.equals(nameB)) || (a.equals(nameB) && b.equals(nameA));
    }

    /**
     * Đổi status và số zombie. Chỉ {@code Graph.updateRoad} được gọi hàm này.
     *
     * @return {@code true} nếu dữ liệu thực sự thay đổi (để Graph biết có cần tăng version không)
     * @throws IllegalArgumentException nếu status null hoặc zombieCount âm
     */
    public boolean update(RoadStatus newStatus, int newZombieCount) {
        checkState(newStatus, newZombieCount);
        if (newStatus == status && newZombieCount == zombieCount) {
            return false;
        }
        status = newStatus;
        zombieCount = newZombieCount;
        return true;
    }

    private static void checkState(RoadStatus status, int zombieCount) {
        if (status == null) {
            throw new IllegalArgumentException("status không được null");
        }
        if (zombieCount < 0) {
            throw new IllegalArgumentException("zombieCount phải >= 0, nhận được " + zombieCount);
        }
    }

    @Override
    public String toString() {
        return endpointA + " - " + endpointB + " [" + status + ", zombies=" + zombieCount
                + ", distance=" + distance + "]";
    }
}
