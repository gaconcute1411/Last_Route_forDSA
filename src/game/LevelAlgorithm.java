package game;

import graph.RouteObjective;

/** Thuật toán mà bảng mô phỏng chiếu cho mỗi màn (D-08). */
public enum LevelAlgorithm {
    /** Màn 1: BFS, hàng đợi (Queue). */
    BFS_QUEUE,
    /** Màn 2: DFS quay lui tìm route ít zombie, ngăn xếp (Stack). */
    DFS_BACKTRACK,
    /** Màn 3: Insertion Sort thứ tự cứu. */
    RESCUE_ORDER;

    /**
     * Route gợi ý lúc bắt đầu màn: màn DFS gợi ý ít zombie nhất; màn BFS và màn 3 (đếm lượt chờ)
     * gợi ý ít road nhất, vì ở đó số lượt quan trọng hơn số zombie.
     */
    public RouteObjective suggestedObjective() {
        if (this == DFS_BACKTRACK) {
            return RouteObjective.LOWEST_ZOMBIES;
        }
        return RouteObjective.FEWEST_EDGES;
    }
}
