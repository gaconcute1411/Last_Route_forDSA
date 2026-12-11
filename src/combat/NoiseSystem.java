package combat;

import java.util.Objects;

/**
 * Quản lý thanh tiếng ồn của trận đấu (0..maxNoise).
 *
 * <p>Class không giữ trạng thái của trận: mức ồn ({@code noiseLevel}) và bộ đếm
 * giảm ồn ({@code noiseDecayMs}) nằm trong {@link CombatEncounter}, nên một
 * NoiseSystem có thể dùng chung cho nhiều trận.
 */
public class NoiseSystem {

    /**
     * Cấu hình tiếng ồn. Giá trị khởi tạo của các trường chính là độ khó NORMAL:
     * muốn chỉnh NORMAL thì sửa trực tiếp các giá trị bên dưới, muốn có độ khó khác thì
     * dùng {@code Config.normal().setBombNoise(60)...}.
     * Không nên sửa Config sau khi đã truyền vào {@link NoiseSystem}.
     */
    public static final class Config {
        // ===== NORMAL =====
        private int maxNoise = 100;
        private long decayIntervalMs = 1000L;
        private int decayPerInterval = 5;
        private int shootNoise = 15;
        private int knifeNoise = 3;
        private int bombNoise = 40;

        public static Config normal() {
            return new Config();
        }

        public int getMaxNoise() {
            return maxNoise;
        }

        public long getDecayIntervalMs() {
            return decayIntervalMs;
        }

        public int getDecayPerInterval() {
            return decayPerInterval;
        }

        public int getShootNoise() {
            return shootNoise;
        }

        public int getKnifeNoise() {
            return knifeNoise;
        }

        public int getBombNoise() {
            return bombNoise;
        }

        public Config setMaxNoise(int maxNoise) {
            if (maxNoise <= 0) {
                throw new IllegalArgumentException("maxNoise phải > 0");
            }
            this.maxNoise = maxNoise;
            return this;
        }

        public Config setDecayIntervalMs(long decayIntervalMs) {
            if (decayIntervalMs <= 0) {
                throw new IllegalArgumentException("decayIntervalMs phải > 0");
            }
            this.decayIntervalMs = decayIntervalMs;
            return this;
        }

        public Config setDecayPerInterval(int decayPerInterval) {
            if (decayPerInterval < 0) {
                throw new IllegalArgumentException("decayPerInterval phải >= 0");
            }
            this.decayPerInterval = decayPerInterval;
            return this;
        }

        public Config setShootNoise(int shootNoise) {
            this.shootNoise = Math.max(0, shootNoise);
            return this;
        }

        public Config setKnifeNoise(int knifeNoise) {
            this.knifeNoise = Math.max(0, knifeNoise);
            return this;
        }

        public Config setBombNoise(int bombNoise) {
            this.bombNoise = Math.max(0, bombNoise);
            return this;
        }
    }

    private final Config config;

    /** Dùng cấu hình NORMAL. */
    public NoiseSystem() {
        this(Config.normal());
    }

    public NoiseSystem(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public Config getConfig() {
        return config;
    }

    /** Mức ồn hiện tại của trận, luôn trong khoảng 0..maxNoise. */
    public int getLevel(CombatEncounter encounter) {
        return Math.min(config.maxNoise, encounter.getNoiseLevel());
    }

    public int getMaxNoise() {
        return config.maxNoise;
    }

    /** Tăng mức ồn (bị chặn ở maxNoise). */
    public void add(CombatEncounter encounter, int amount) {
        encounter.setNoiseLevel(Math.min(config.maxNoise, encounter.getNoiseLevel() + amount));
    }

    public void onShoot(CombatEncounter encounter) {
        add(encounter, config.shootNoise);
    }

    public void onKnife(CombatEncounter encounter) {
        add(encounter, config.knifeNoise);
    }

    public void onBomb(CombatEncounter encounter) {
        add(encounter, config.bombNoise);
    }

    /**
     * Giảm ồn dần theo thời gian: cứ mỗi {@code decayIntervalMs} giảm {@code decayPerInterval}.
     * Phần thời gian lẻ được cộng dồn sang lần gọi sau, nên chia nhỏ tick không làm sai tốc độ giảm.
     */
    public void update(CombatEncounter encounter, long stepMs) {
        if (stepMs <= 0) {
            return;
        }
        encounter.setNoiseDecayMs(encounter.getNoiseDecayMs() + stepMs);
        while (encounter.getNoiseDecayMs() >= config.decayIntervalMs) {
            encounter.setNoiseDecayMs(encounter.getNoiseDecayMs() - config.decayIntervalMs);
            encounter.setNoiseLevel(encounter.getNoiseLevel() - config.decayPerInterval);
        }
    }
}
