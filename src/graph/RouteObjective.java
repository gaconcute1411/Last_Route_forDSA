package graph;

/**
 * Mục tiêu tối ưu khi tìm đường.
 *
 * <p>Khác với {@link RouteStrategy} (quy định ĐƯỢC PHÉP đi loại đường nào),
 * RouteObjective quy định route nào được coi là TỐT NHẤT.
 */
public enum RouteObjective {
    /** Ít con đường nhất (BFS). Mọi road trừ BLOCKED đều được đi. */
    FEWEST_EDGES,
    /** Ít zombie nhất (DFS quay lui). Hòa thì ít road hơn, rồi so tên địa điểm. */
    LOWEST_ZOMBIES
}
