package model;

/** Trạng thái một road. Chỉ BLOCKED là không đi được. */
public enum RoadStatus {
    SAFE(0),
    DANGEROUS(2),
    INFESTED(5),
    BLOCKED(0);

    private final int defaultZombieCount;

    RoadStatus(int defaultZombieCount) {
        this.defaultZombieCount = defaultZombieCount;
    }

    public boolean isPassable() {
        return this != BLOCKED;
    }

    /**
     * Số zombie mặc định khi tạo road mà không ghi rõ số zombie.
     * Trùng với ước lượng cũ của {@code RouteEvaluator} (0 / 2 / 5) để kết quả route không đổi.
     */
    public int defaultZombieCount() {
        return defaultZombieCount;
    }
}
