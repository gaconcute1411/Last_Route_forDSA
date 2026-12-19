package game;

import graph.RouteObjective;

/** Thuật toán mà bảng mô phỏng chiếu cho mỗi màn (D-08). */
public enum LevelAlgorithm {
    /** Màn 1: BFS, hàng đợi (Queue). */
    BFS_QUEUE,
    /** Màn 2: DFS quay lui tìm route ít zombie, ngăn xếp (Stack). */
    DFS_BACKTRACK,
    /** Màn 3: DFS tìm thành phần liên thông. */
    CONNECTED_COMPONENTS,
    /** Màn 4: Insertion Sort thứ tự cứu. */
    RESCUE_ORDER,
    /** Màn 5: BFS tính lại route mỗi khi bản đồ đổi. */
    BFS_REPLAN;

    /**
     * Route gợi ý lúc bắt đầu màn: màn DFS gợi ý ít zombie nhất; màn BFS và màn 4 (đếm lượt chờ)
     * gợi ý ít road nhất, vì ở đó số lượt quan trọng hơn số zombie.
     */
    public RouteObjective suggestedObjective() {
        if (this == DFS_BACKTRACK || this == CONNECTED_COMPONENTS) {
            return RouteObjective.LOWEST_ZOMBIES;
        }
        return RouteObjective.FEWEST_EDGES;
    }
}
