package graph;

import java.util.List;

/**
 * Kết quả tìm đường, chỉ đọc (immutable): tạo xong không sửa được.
 *
 * <p>Tạo bằng {@link RouteEvaluator#evaluate} (có route) hoặc {@link #notFound} (không có route).
 */
public final class RouteResult {

    private final List<String> nodeIds;
    private final long graphVersion;
    private final int hops;
    private final int estimatedZombies;
    private final int totalDistance;
    private final boolean reachable;
    private final boolean searchComplete;

    /**
     * @param nodeIds          các địa điểm theo thứ tự đi, gồm điểm đầu và đích; rỗng nếu không có route
     * @param graphVersion     version của Graph lúc tính route
     * @param estimatedZombies tổng zombie dự kiến trên route
     * @param totalDistance    tổng distance của các road trên route
     * @param searchComplete   true nếu đã xét hết mọi khả năng; false nếu dừng sớm vì chạm giới hạn
     */
    public RouteResult(List<String> nodeIds, long graphVersion, int estimatedZombies,
                       int totalDistance, boolean searchComplete) {
        this.nodeIds = List.copyOf(nodeIds); // bản sao chỉ đọc
        this.graphVersion = graphVersion;
        this.estimatedZombies = estimatedZombies;
        this.totalDistance = totalDistance;
        this.searchComplete = searchComplete;
        this.reachable = !this.nodeIds.isEmpty();
        this.hops = reachable ? this.nodeIds.size() - 1 : 0;
    }

    /** Không tìm được route; đã xét hết mọi khả năng. */
    public static RouteResult notFound() {
        return notFound(true);
    }

    /** Không tìm được route; {@code searchComplete = false} nghĩa là dừng sớm vì chạm giới hạn. */
    public static RouteResult notFound(boolean searchComplete) {
        return new RouteResult(List.of(), 0L, 0, 0, searchComplete);
    }

    public List<String> getNodeIds() {
        return nodeIds;
    }

    public long getGraphVersion() {
        return graphVersion;
    }

    /** Số road phải đi qua ({@code nodeIds.size() - 1}), 0 nếu không có route. */
    public int getHops() {
        return hops;
    }

    public int getEstimatedZombies() {
        return estimatedZombies;
    }

    public int getTotalDistance() {
        return totalDistance;
    }

    public boolean isReachable() {
        return reachable;
    }

    /** false nếu tìm kiếm dừng sớm: route trả về là tốt nhất đã thấy, chưa chắc tối ưu. */
    public boolean isSearchComplete() {
        return searchComplete;
    }

    @Override
    public String toString() {
        if (!reachable) {
            return "RouteResult{not reachable, searchComplete=" + searchComplete + "}";
        }
        return "RouteResult{" + nodeIds
                + ", hops=" + hops
                + ", zombies=" + estimatedZombies
                + ", distance=" + totalDistance
                + ", searchComplete=" + searchComplete + "}";
    }
}
