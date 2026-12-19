package game;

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
    BFS_REPLAN
}
