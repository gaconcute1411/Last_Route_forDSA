package combat;

import java.util.Objects;

/**
 * Hồ sơ độ khó/bối cảnh của một trận: tỉ lệ loại zombie, số zombie đồng thời tối đa,
 * tầm phát hiện và có boss hay không. Bất biến (immutable).
 *
 * <p>{@link #NORMAL} là hồ sơ kế thừa: WaveManager và ZombieAI thấy {@link #isLegacy()}
 * thì dùng nguyên công thức theo Config như trước khi có CombatProfile.
 */
public final class CombatProfile {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;

    /** Hành vi cũ: các con số bên trong chỉ để tham khảo (tương ứng stage 1). */
    public static final CombatProfile NORMAL =
            new CombatProfile("NORMAL", 77, 20, 3, 4, 6.0, false, true);

    private static final CombatProfile[] LEVELS = {
            new CombatProfile("LEVEL_1", 77, 20,  3, 4, 6.0, false, false),
            new CombatProfile("LEVEL_2", 70, 23,  7, 5, 6.5, false, false),
            new CombatProfile("LEVEL_3", 63, 26, 11, 5, 7.0, false, false),
            new CombatProfile("LEVEL_4", 56, 29, 15, 6, 7.5, false, false),
            new CombatProfile("LEVEL_5", 49, 32, 19, 6, 8.0, true,  false),
    };

    private final String name;
    private final int walkerPercent;
    private final int runnerPercent;
    private final int tankPercent;
    private final int maxZombies;
    private final double detectionRange;
    private final boolean hasBoss;
    private final boolean legacy;

    /** Hồ sơ tùy chỉnh: ba tỉ lệ (%) phải >= 0 và có tổng bằng 100. */
    public CombatProfile(String name, int walkerPercent, int runnerPercent, int tankPercent,
                         int maxZombies, double detectionRange, boolean hasBoss) {
        this(name, walkerPercent, runnerPercent, tankPercent, maxZombies,
                detectionRange, hasBoss, false);
    }

    private CombatProfile(String name, int walkerPercent, int runnerPercent, int tankPercent,
                          int maxZombies, double detectionRange, boolean hasBoss,
                          boolean legacy) {
        if (walkerPercent < 0 || runnerPercent < 0 || tankPercent < 0) {
            throw new IllegalArgumentException("Tỉ lệ zombie không được âm");
        }
        if (walkerPercent + runnerPercent + tankPercent != 100) {
            throw new IllegalArgumentException(
                    "WALKER + RUNNER + TANK phải bằng 100, hiện là "
                            + (walkerPercent + runnerPercent + tankPercent));
        }
        if (maxZombies <= 0) {
            throw new IllegalArgumentException("maxZombies phải > 0");
        }
        if (detectionRange < 0 || Double.isNaN(detectionRange)) {
            throw new IllegalArgumentException("detectionRange phải >= 0");
        }
        this.name = Objects.requireNonNull(name, "name");
        this.walkerPercent = walkerPercent;
        this.runnerPercent = runnerPercent;
        this.tankPercent = tankPercent;
        this.maxZombies = maxZombies;
        this.detectionRange = detectionRange;
        this.hasBoss = hasBoss;
        this.legacy = legacy;
    }

    /**
     * Hồ sơ cho màn 1..5.
     *
     * @throws IllegalArgumentException nếu level nằm ngoài 1..5
     */
    public static CombatProfile forLevel(int level) {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("level phải trong khoảng " + MIN_LEVEL
                    + ".." + MAX_LEVEL + ", nhận được " + level);
        }
        return LEVELS[level - 1];
    }

    /** Như {@link #forLevel} nhưng kẹp level về 1..5 thay vì ném lỗi. */
    public static CombatProfile forLevelClamped(int level) {
        return forLevel(Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level)));
    }

    public String getName() {
        return name;
    }

    public int getWalkerPercent() {
        return walkerPercent;
    }

    public int getRunnerPercent() {
        return runnerPercent;
    }

    public int getTankPercent() {
        return tankPercent;
    }

    /** Số zombie tối đa có mặt đồng thời trên sân. */
    public int getMaxZombies() {
        return maxZombies;
    }

    /** Tầm phát hiện (mét game): người chơi lại gần hơn mức này thì zombie IDLE thức dậy. */
    public double getDetectionRange() {
        return detectionRange;
    }

    public boolean hasBoss() {
        return hasBoss;
    }

    /** true nếu là hồ sơ NORMAL kế thừa: các hệ thống dùng công thức theo Config cũ. */
    public boolean isLegacy() {
        return legacy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CombatProfile)) {
            return false;
        }
        CombatProfile p = (CombatProfile) o;
        return walkerPercent == p.walkerPercent && runnerPercent == p.runnerPercent
                && tankPercent == p.tankPercent && maxZombies == p.maxZombies
                && Double.compare(detectionRange, p.detectionRange) == 0
                && hasBoss == p.hasBoss && legacy == p.legacy && name.equals(p.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, walkerPercent, runnerPercent, tankPercent,
                maxZombies, detectionRange, hasBoss, legacy);
    }

    @Override
    public String toString() {
        return "CombatProfile{" + name + ", walker=" + walkerPercent + "%, runner="
                + runnerPercent + "%, tank=" + tankPercent + "%, maxZombies=" + maxZombies
                + ", detectionRange=" + detectionRange + ", hasBoss=" + hasBoss
                + (legacy ? ", legacy" : "") + "}";
    }
}