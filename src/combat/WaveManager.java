package combat;

import model.Zombie;
import model.ZombieType;

import java.util.Objects;
import java.util.Random;

/**
 * Quản lý hàng đợi zombie dự bị và nhịp thả zombie vào trận.
 *
 * <p><b>Không bao giờ sinh vô hạn:</b> toàn bộ zombie của trận được tạo một lần duy nhất
 * trong {@link #prepareWave} (tối đa {@code maxWaveSize}); sau đó {@link #update} chỉ
 * chuyển zombie từ hàng đợi hữu hạn đó ra sân, mỗi bước tối đa một con, và không bao giờ
 * vượt số zombie đồng thời cho phép. Khi hàng đợi cạn thì không còn zombie nào xuất hiện nữa.
 *
 * <p>Class không giữ trạng thái của trận: hàng đợi và bộ đếm nhịp thả nằm trong
 * {@link CombatEncounter}.
 */
public class WaveManager {

    /**
     * Cấu hình sinh quái. Giá trị khởi tạo của các trường chính là độ khó NORMAL.
     * Không nên sửa Config sau khi đã truyền vào {@link WaveManager}.
     */
    public static final class Config {
        // ===== NORMAL =====
        /** Số zombie xuất hiện ngay khi bắt đầu trận. */
        private int initialActive = 3;
        /** Số zombie đồng thời trên sân: baseMaxActive + stage/2, tối đa maxActiveCap. */
        private int baseMaxActive = 4;
        private int maxActiveCap = 10;
        /** Nhịp thả: base - perStage*stage - perNoisePoint*noise, không thấp hơn min. */
        private long baseSpawnIntervalMs = 3000L;
        private long minSpawnIntervalMs = 500L;
        private long reductionPerStageMs = 150L;
        private long reductionPerNoisePointMs = 15L;
        /** Khoảng cách xuất hiện so với người chơi. */
        private double spawnDistanceMin = 10.0;
        private double spawnDistanceMax = 18.0;
        /** Trọng số (%) TANK và RUNNER theo cấp độ; phần còn lại là WALKER. */
        private int tankBaseWeight = 3;
        private int tankWeightPerStage = 4;
        private int tankWeightCap = 30;
        private int runnerBaseWeight = 20;
        private int runnerWeightPerStage = 3;
        private int runnerWeightCap = 40;
        /** Chặn trên số zombie của một trận, tránh tạo hàng đợi khổng lồ. */
        private int maxWaveSize = 10_000;

        public static Config normal() {
            return new Config();
        }

        public int getInitialActive() {
            return initialActive;
        }

        public int getBaseMaxActive() {
            return baseMaxActive;
        }

        public int getMaxActiveCap() {
            return maxActiveCap;
        }

        public long getBaseSpawnIntervalMs() {
            return baseSpawnIntervalMs;
        }

        public long getMinSpawnIntervalMs() {
            return minSpawnIntervalMs;
        }

        public long getReductionPerStageMs() {
            return reductionPerStageMs;
        }

        public long getReductionPerNoisePointMs() {
            return reductionPerNoisePointMs;
        }

        public double getSpawnDistanceMin() {
            return spawnDistanceMin;
        }

        public double getSpawnDistanceMax() {
            return spawnDistanceMax;
        }

        public int getMaxWaveSize() {
            return maxWaveSize;
        }

        public Config setInitialActive(int initialActive) {
            this.initialActive = Math.max(0, initialActive);
            return this;
        }

        public Config setBaseMaxActive(int baseMaxActive) {
            this.baseMaxActive = Math.max(1, baseMaxActive);
            return this;
        }

        public Config setMaxActiveCap(int maxActiveCap) {
            this.maxActiveCap = Math.max(1, maxActiveCap);
            return this;
        }

        public Config setBaseSpawnIntervalMs(long baseSpawnIntervalMs) {
            this.baseSpawnIntervalMs = Math.max(0L, baseSpawnIntervalMs);
            return this;
        }

        public Config setMinSpawnIntervalMs(long minSpawnIntervalMs) {
            this.minSpawnIntervalMs = Math.max(0L, minSpawnIntervalMs);
            return this;
        }

        public Config setReductionPerStageMs(long reductionPerStageMs) {
            this.reductionPerStageMs = Math.max(0L, reductionPerStageMs);
            return this;
        }

        public Config setReductionPerNoisePointMs(long reductionPerNoisePointMs) {
            this.reductionPerNoisePointMs = Math.max(0L, reductionPerNoisePointMs);
            return this;
        }

        public Config setSpawnDistance(double min, double max) {
            if (min < 0 || max < min) {
                throw new IllegalArgumentException("Cần 0 <= min <= max");
            }
            this.spawnDistanceMin = min;
            this.spawnDistanceMax = max;
            return this;
        }

        /** Trọng số TANK: base + perStage*(stage-1), tối đa cap (đơn vị %). */
        public Config setTankWeight(int base, int perStage, int cap) {
            this.tankBaseWeight = Math.max(0, base);
            this.tankWeightPerStage = Math.max(0, perStage);
            this.tankWeightCap = Math.max(0, cap);
            return this;
        }

        /** Trọng số RUNNER: base + perStage*(stage-1), tối đa cap (đơn vị %). */
        public Config setRunnerWeight(int base, int perStage, int cap) {
            this.runnerBaseWeight = Math.max(0, base);
            this.runnerWeightPerStage = Math.max(0, perStage);
            this.runnerWeightCap = Math.max(0, cap);
            return this;
        }

        public Config setMaxWaveSize(int maxWaveSize) {
            if (maxWaveSize <= 0) {
                throw new IllegalArgumentException("maxWaveSize phải > 0");
            }
            this.maxWaveSize = maxWaveSize;
            return this;
        }
    }

    private final Config config;
    private final CombatProfile profile;

    /** Dùng cấu hình NORMAL. */
    public WaveManager() {
        this(Config.normal());
    }

    public WaveManager(Config config) {
        this(config, CombatProfile.NORMAL);
    }

    /** Dùng Config NORMAL cùng một CombatProfile. */
    public WaveManager(CombatProfile profile) {
        this(Config.normal(), profile);
    }

    public WaveManager(Config config, CombatProfile profile) {
        this.config = Objects.requireNonNull(config, "config");
        this.profile = Objects.requireNonNull(profile, "profile");
        if (config.tankWeightCap + config.runnerWeightCap > 100) {
            throw new IllegalArgumentException(
                    "tankWeightCap + runnerWeightCap không được vượt quá 100");
        }
    }

    public Config getConfig() {
        return config;
    }

    public CombatProfile getProfile() {
        return profile;
    }

    /**
     * Tạo toàn bộ zombie của trận (theo cấp độ và seed) vào hàng đợi, thả sẵn vài con đầu tiên
     * và đặt đồng hồ nhịp thả. Cùng seed và cùng cấp độ luôn cho cùng danh sách zombie.
     * Cấp độ lấy từ {@link CombatEncounter#getStageLevel()}.
     *
     * @throws IllegalArgumentException nếu zombieCount không nằm trong 1..maxWaveSize
     */
    public void prepareWave(CombatEncounter encounter, int zombieCount, long seed) {
        Objects.requireNonNull(encounter, "encounter");
        if (zombieCount <= 0) {
            throw new IllegalArgumentException("zombieCount phải > 0");
        }
        if (zombieCount > config.maxWaveSize) {
            throw new IllegalArgumentException("zombieCount " + zombieCount
                    + " vượt giới hạn maxWaveSize " + config.maxWaveSize);
        }

        int stage = Math.max(1, encounter.getStageLevel());
        Random rng = new Random(seed);

        int tankWeight;
        int runnerWeight;
        int walkerWeight;
        if (profile.isLegacy()) {
            tankWeight = (int) Math.min(config.tankWeightCap,
                    config.tankBaseWeight + (long) config.tankWeightPerStage * (stage - 1));
            runnerWeight = (int) Math.min(config.runnerWeightCap,
                    config.runnerBaseWeight + (long) config.runnerWeightPerStage * (stage - 1));
            walkerWeight = 100 - tankWeight - runnerWeight;
        } else {
            tankWeight = profile.getTankPercent();
            runnerWeight = profile.getRunnerPercent();
            walkerWeight = profile.getWalkerPercent();
        }

        boolean bossLast = !profile.isLegacy() && profile.hasBoss();

        encounter.getActiveZombies().clear();
        encounter.getSpawnQueue().clear();

        for (int i = 1; i <= zombieCount; i++) {
            int roll = rng.nextInt(100);
            ZombieType type;
            if (roll < walkerWeight) {
                type = ZombieType.WALKER;
            } else if (roll < walkerWeight + runnerWeight) {
                type = ZombieType.RUNNER;
            } else {
                type = ZombieType.TANK;
            }
            double distance = config.spawnDistanceMin
                    + rng.nextDouble() * (config.spawnDistanceMax - config.spawnDistanceMin);
            if (bossLast && i == zombieCount) {
                // Boss là con cuối cùng của hàng đợi: xuất hiện sau cùng nhưng vẫn phải hạ gục mới thắng.
                // Vẫn tiêu thụ rng như zombie thường nên các con trước đó giữ nguyên theo seed.
                encounter.getSpawnQueue().add(Zombie.createBoss(i, ZombieType.TANK,
                        config.spawnDistanceMax, profile.getBossHpMultiplier(),
                        profile.getBossDamageMultiplier(), profile.getBossScale()));
            } else {
                encounter.getSpawnQueue().add(new Zombie(i, type, distance));
            }
        }

        int initial = Math.min(config.initialActive, zombieCount);
        for (int i = 0; i < initial; i++) {
            releaseNext(encounter);
        }
        encounter.setSpawnTimerMs(spawnIntervalMs(stage, encounter.getNoiseLevel()));
    }

    /**
     * Thả zombie theo nhịp. Mỗi bước tối đa một con. Zombie được thả khi sân trống
     * (để trận không bị đứng chờ) hoặc khi đồng hồ về 0 và sân còn chỗ. Sau mỗi lần thả,
     * nhịp tiếp theo được tính lại theo mức ồn hiện tại, nên ồn càng cao quái xuất hiện càng dồn dập.
     */
    public void update(CombatEncounter encounter, long stepMs, NoiseSystem noise) {
        Objects.requireNonNull(encounter, "encounter");
        Objects.requireNonNull(noise, "noise");
        if (encounter.getSpawnQueue().isEmpty()) {
            return;
        }
        encounter.setSpawnTimerMs(encounter.getSpawnTimerMs() - stepMs);

        boolean fieldEmpty = encounter.getActiveZombies().isEmpty();
        boolean hasRoom = encounter.getActiveZombies().size()
                < getMaxActive(encounter.getStageLevel());
        if (fieldEmpty || (encounter.getSpawnTimerMs() <= 0 && hasRoom)) {
            releaseNext(encounter);
            encounter.setSpawnTimerMs(
                    spawnIntervalMs(encounter.getStageLevel(), noise.getLevel(encounter)));
        }
    }

    /** Còn zombie nào chờ trong hàng đợi không. */
    public boolean hasPending(CombatEncounter encounter) {
        return !encounter.getSpawnQueue().isEmpty();
    }

    /** Số zombie tối đa được phép có mặt cùng lúc ở cấp độ này. */
    public int getMaxActive(int stageLevel) {
        if (!profile.isLegacy()) {
            return profile.getMaxZombies();
        }
        return Math.min(config.maxActiveCap, config.baseMaxActive + stageLevel / 2);
    }

    /** Khoảng thời gian giữa hai lần thả quái ở cấp độ và mức ồn cho trước. */
    public long getSpawnIntervalMs(int stageLevel, int noiseLevel) {
        return spawnIntervalMs(stageLevel, noiseLevel);
    }

    private long spawnIntervalMs(int stageLevel, int noiseLevel) {
        long interval = config.baseSpawnIntervalMs
                - config.reductionPerStageMs * stageLevel
                - config.reductionPerNoisePointMs * noiseLevel;
        return Math.max(config.minSpawnIntervalMs, interval);
    }

    private void releaseNext(CombatEncounter encounter) {
        Zombie next = encounter.getSpawnQueue().poll();
        if (next != null) {
            encounter.getActiveZombies().add(next);
        }
    }
}