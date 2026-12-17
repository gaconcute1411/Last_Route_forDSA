package combat;

import java.util.Objects;

/**
 * Hồ sơ độ khó/bối cảnh của một trận: tỉ lệ loại zombie, số zombie đồng thời tối đa,
 * tầm phát hiện, có boss hay không, và (P-08) màn đêm cùng thông số boss. Bất biến (immutable).
 *
 * <p>{@link #NORMAL} là hồ sơ kế thừa: WaveManager và ZombieAI thấy {@link #isLegacy()}
 * thì dùng nguyên công thức theo Config như trước khi có CombatProfile.
 *
 * <p>Màn đêm ({@link #isNight()}): zombie chỉ phát hiện người chơi khi lại gần hơn
 * {@link #getDetectionRange()} và UI chỉ vẽ rõ zombie trong {@link #getVisibilityRange()}.
 * Boss ({@link #hasBoss()}): WaveManager đổi con cuối hàng đợi thành boss với máu, sát thương
 * và kích thước nhân theo các hệ số {@code boss*}.
 */
public final class CombatProfile {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;

    /** Tầm nhìn "vô hạn": ban ngày UI không làm mờ zombie theo khoảng cách. */
    public static final double UNLIMITED_VISIBILITY = Double.POSITIVE_INFINITY;

    private static final double DEFAULT_BOSS_HP_MULTIPLIER = 3.0;
    private static final double DEFAULT_BOSS_DAMAGE_MULTIPLIER = 1.5;
    private static final double DEFAULT_BOSS_SCALE = 1.35;

    /** Hành vi cũ: các con số bên trong chỉ để tham khảo (tương ứng stage 1). */
    public static final CombatProfile NORMAL = new CombatProfile("NORMAL", 77, 20, 3, 4, 6.0,
            false, false, UNLIMITED_VISIBILITY,
            DEFAULT_BOSS_HP_MULTIPLIER, DEFAULT_BOSS_DAMAGE_MULTIPLIER, DEFAULT_BOSS_SCALE, true);

    private static final CombatProfile[] LEVELS = {
            level("LEVEL_1", 77, 20,  3, 4, 6.0, false, false, UNLIMITED_VISIBILITY),
            level("LEVEL_2", 70, 23,  7, 5, 6.5, false, false, UNLIMITED_VISIBILITY),
            // Màn 3 ban đêm: phát hiện hẹp hơn mọi màn khác, UI chỉ thấy rõ trong 12 m.
            level("LEVEL_3", 63, 26, 11, 5, 4.5, false, true, 12.0),
            level("LEVEL_4", 56, 29, 15, 6, 7.5, false, false, UNLIMITED_VISIBILITY),
            // Màn 5 có boss.
            level("LEVEL_5", 49, 32, 19, 6, 8.0, true,  false, UNLIMITED_VISIBILITY),
    };

    private final String name;
    private final int walkerPercent;
    private final int runnerPercent;
    private final int tankPercent;
    private final int maxZombies;
    private final double detectionRange;
    private final boolean hasBoss;
    private final boolean night;
    private final double visibilityRange;
    private final double bossHpMultiplier;
    private final double bossDamageMultiplier;
    private final double bossScale;
    private final boolean legacy;

    /** Hồ sơ tùy chỉnh ban ngày: ba tỉ lệ (%) phải >= 0 và có tổng bằng 100. */
    public CombatProfile(String name, int walkerPercent, int runnerPercent, int tankPercent,
                         int maxZombies, double detectionRange, boolean hasBoss) {
        this(name, walkerPercent, runnerPercent, tankPercent, maxZombies, detectionRange,
                hasBoss, false, UNLIMITED_VISIBILITY,
                DEFAULT_BOSS_HP_MULTIPLIER, DEFAULT_BOSS_DAMAGE_MULTIPLIER, DEFAULT_BOSS_SCALE,
                false);
    }

    /** Hồ sơ tùy chỉnh đầy đủ (màn đêm, tầm nhìn, thông số boss). */
    public CombatProfile(String name, int walkerPercent, int runnerPercent, int tankPercent,
                         int maxZombies, double detectionRange, boolean hasBoss,
                         boolean night, double visibilityRange,
                         double bossHpMultiplier, double bossDamageMultiplier, double bossScale) {
        this(name, walkerPercent, runnerPercent, tankPercent, maxZombies, detectionRange,
                hasBoss, night, visibilityRange,
                bossHpMultiplier, bossDamageMultiplier, bossScale, false);
    }

    private static CombatProfile level(String name, int walker, int runner, int tank,
                                       int maxZombies, double detectionRange, boolean hasBoss,
                                       boolean night, double visibilityRange) {
        return new CombatProfile(name, walker, runner, tank, maxZombies, detectionRange,
                hasBoss, night, visibilityRange,
                DEFAULT_BOSS_HP_MULTIPLIER, DEFAULT_BOSS_DAMAGE_MULTIPLIER, DEFAULT_BOSS_SCALE,
                false);
    }

    private CombatProfile(String name, int walkerPercent, int runnerPercent, int tankPercent,
                          int maxZombies, double detectionRange, boolean hasBoss,
                          boolean night, double visibilityRange,
                          double bossHpMultiplier, double bossDamageMultiplier, double bossScale,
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
        if (!(visibilityRange > 0)) {
            throw new IllegalArgumentException("visibilityRange phải > 0");
        }
        if (!(bossHpMultiplier > 0) || !(bossDamageMultiplier > 0) || !(bossScale > 0)
                || Double.isInfinite(bossHpMultiplier) || Double.isInfinite(bossDamageMultiplier)
                || Double.isInfinite(bossScale)) {
            throw new IllegalArgumentException("Hệ số boss phải hữu hạn và > 0");
        }
        this.name = Objects.requireNonNull(name, "name");
        this.walkerPercent = walkerPercent;
        this.runnerPercent = runnerPercent;
        this.tankPercent = tankPercent;
        this.maxZombies = maxZombies;
        this.detectionRange = detectionRange;
        this.hasBoss = hasBoss;
        this.night = night;
        this.visibilityRange = visibilityRange;
        this.bossHpMultiplier = bossHpMultiplier;
        this.bossDamageMultiplier = bossDamageMultiplier;
        this.bossScale = bossScale;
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

    /** Trận ban đêm: UI tối đi và chỉ vẽ rõ zombie trong {@link #getVisibilityRange()}. */
    public boolean isNight() {
        return night;
    }

    /** Tầm nhìn (mét game) của người chơi; {@link #UNLIMITED_VISIBILITY} nếu không giới hạn. */
    public double getVisibilityRange() {
        return visibilityRange;
    }

    /** Máu boss = máu tối đa của TANK nhân hệ số này. */
    public double getBossHpMultiplier() {
        return bossHpMultiplier;
    }

    /** Sát thương mỗi cú cắn của boss nhân thêm hệ số này. */
    public double getBossDamageMultiplier() {
        return bossDamageMultiplier;
    }

    /** Boss được vẽ to hơn zombie thường chừng này lần. */
    public double getBossScale() {
        return bossScale;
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
                && hasBoss == p.hasBoss && night == p.night
                && Double.compare(visibilityRange, p.visibilityRange) == 0
                && Double.compare(bossHpMultiplier, p.bossHpMultiplier) == 0
                && Double.compare(bossDamageMultiplier, p.bossDamageMultiplier) == 0
                && Double.compare(bossScale, p.bossScale) == 0
                && legacy == p.legacy && name.equals(p.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, walkerPercent, runnerPercent, tankPercent, maxZombies,
                detectionRange, hasBoss, night, visibilityRange, bossHpMultiplier,
                bossDamageMultiplier, bossScale, legacy);
    }

    @Override
    public String toString() {
        return "CombatProfile{" + name + ", walker=" + walkerPercent + "%, runner="
                + runnerPercent + "%, tank=" + tankPercent + "%, maxZombies=" + maxZombies
                + ", detectionRange=" + detectionRange + ", hasBoss=" + hasBoss
                + (night ? ", night, visibility=" + visibilityRange : "")
                + (legacy ? ", legacy" : "") + "}";
    }
}