package combat;

import model.Zombie;
import model.ZombieType;

import java.util.Objects;

/**
 * Trí tuệ của từng con zombie: chuyển trạng thái, di chuyển và gây sát thương.
 *
 * <pre>
 * IDLE --(ồn lớn hoặc người chơi lại gần)--> DETECT --(hết thời gian phản ứng)--> CHASE
 * CHASE --(vào tầm đánh)--> ATTACK --(hết máu ở bất kỳ trạng thái nào)--> DEAD
 * </pre>
 *
 * <p>Class không giữ trạng thái: mọi dữ liệu nằm trong {@link Zombie}, nên một ZombieAI
 * có thể điều khiển nhiều zombie ở nhiều trận. Class cũng không biết gì về
 * {@link CombatEncounter}; mức ồn và cấp độ được truyền vào qua tham số.
 */
public class ZombieAI {

    /**
     * Cấu hình AI. Giá trị khởi tạo của các trường chính là độ khó NORMAL.
     * Không nên sửa Config sau khi đã truyền vào {@link ZombieAI}.
     */
    public static final class Config {
        // ===== NORMAL =====
        /** Khi IDLE, zombie lê bước với tốc độ = speed * hệ số này. */
        private double idleSpeedFactor = 0.25;
        /** Người chơi lại gần hơn khoảng cách này thì zombie IDLE phát hiện. */
        private double wakeDistance = 6.0;
        /** Mức ồn từ ngưỡng này trở lên thì zombie IDLE phát hiện. */
        private int wakeNoise = 20;
        /** Thời gian phản ứng ở trạng thái DETECT (ms). 0 = chuyển sang CHASE ngay. */
        private long detectDelayMs = 300L;
        /** Hồi chiêu giữa hai lần cắn (giây). */
        private double attackCooldownSec = 1.5;
        /** Sát thương tăng thêm mỗi cấp độ sau cấp 1 (0.10 = +10%). */
        private double damageBonusPerStage = 0.10;

        public static Config normal() {
            return new Config();
        }

        public double getIdleSpeedFactor() {
            return idleSpeedFactor;
        }

        public double getWakeDistance() {
            return wakeDistance;
        }

        public int getWakeNoise() {
            return wakeNoise;
        }

        public long getDetectDelayMs() {
            return detectDelayMs;
        }

        public double getAttackCooldownSec() {
            return attackCooldownSec;
        }

        public double getDamageBonusPerStage() {
            return damageBonusPerStage;
        }

        public Config setIdleSpeedFactor(double idleSpeedFactor) {
            this.idleSpeedFactor = Math.max(0.0, idleSpeedFactor);
            return this;
        }

        public Config setWakeDistance(double wakeDistance) {
            this.wakeDistance = Math.max(0.0, wakeDistance);
            return this;
        }

        public Config setWakeNoise(int wakeNoise) {
            this.wakeNoise = wakeNoise;
            return this;
        }

        public Config setDetectDelayMs(long detectDelayMs) {
            this.detectDelayMs = Math.max(0L, detectDelayMs);
            return this;
        }

        public Config setAttackCooldownSec(double attackCooldownSec) {
            this.attackCooldownSec = Math.max(0.0, attackCooldownSec);
            return this;
        }

        public Config setDamageBonusPerStage(double damageBonusPerStage) {
            this.damageBonusPerStage = Math.max(0.0, damageBonusPerStage);
            return this;
        }
    }

    private final Config config;
    private final CombatProfile profile;

    /** Dùng cấu hình NORMAL. */
    public ZombieAI() {
        this(Config.normal());
    }

    public ZombieAI(Config config) {
        this(config, CombatProfile.NORMAL);
    }

    /** Dùng Config NORMAL cùng một CombatProfile. */
    public ZombieAI(CombatProfile profile) {
        this(Config.normal(), profile);
    }

    public ZombieAI(Config config, CombatProfile profile) {
        this.config = Objects.requireNonNull(config, "config");
        this.profile = Objects.requireNonNull(profile, "profile");
    }

    public Config getConfig() {
        return config;
    }

    public CombatProfile getProfile() {
        return profile;
    }

    /** Tầm phát hiện đang áp dụng: theo profile, trừ khi là NORMAL kế thừa. */
    private double wakeDistance() {
        return profile.isLegacy() ? config.wakeDistance : profile.getDetectionRange();
    }

    /**
     * Cập nhật một zombie trong {@code stepMs} mili giây: giảm hồi chiêu, đổi trạng thái,
     * tiến lại gần người chơi theo tốc độ của loại zombie, và cắn nếu đã vào tầm đánh
     * và hết hồi chiêu.
     *
     * @param noiseLevel         mức ồn hiện tại (để zombie IDLE phát hiện tiếng động)
     * @param stageLevel         cấp độ màn chơi (sát thương tăng theo cấp)
     * @param damageMultiplier   hệ số sát thương người chơi phải chịu (1.0 = bình thường,
     *                           0.5 = đang dùng serum)
     * @return sát thương gây ra cho người chơi trong bước này, 0 nếu không cắn
     */
    public int update(Zombie zombie, long stepMs, int noiseLevel, int stageLevel,
                      double damageMultiplier) {
        Objects.requireNonNull(zombie, "zombie");
        if (zombie.isDead()) {
            zombie.setState(Zombie.State.DEAD);
            return 0;
        }

        double dt = stepMs / 1000.0;
        ZombieType type = zombie.getType();
        double range = type.getAttackRange();

        zombie.setAttackCooldown(zombie.getAttackCooldown() - dt);

                // IDLE: lững thững tiến lại, bị đánh thức bởi tiếng ồn hoặc khi người chơi lại gần.
        if (zombie.getState() == Zombie.State.IDLE) {
            if (noiseLevel >= config.wakeNoise
                    || zombie.getDistanceToPlayer() <= wakeDistance()) {
                zombie.setState(Zombie.State.DETECT);
                zombie.setDetectTimer(config.detectDelayMs / 1000.0);
                return 0;
            }
            double drifted = zombie.getDistanceToPlayer()
                    - type.getSpeed() * config.idleSpeedFactor * dt;
            zombie.setDistanceToPlayer(Math.max(range, drifted));
            return 0;
        }


        // DETECT: đứng yên phản ứng, hết thời gian thì đuổi theo.
        if (zombie.getState() == Zombie.State.DETECT) {
            zombie.setDetectTimer(zombie.getDetectTimer() - dt);
            if (zombie.getDetectTimer() > 0) {
                return 0;
            }
            zombie.setState(Zombie.State.CHASE);
        }

        // CHASE / ATTACK: tiến lại gần theo tốc độ của từng loại, tối đa tới sát tầm đánh.
        double distance = zombie.getDistanceToPlayer();
        if (distance > range) {
            distance = Math.max(range, distance - type.getSpeed() * dt);
            zombie.setDistanceToPlayer(distance);
        }

        if (distance <= range) {
            zombie.setState(Zombie.State.ATTACK);
            if (zombie.getAttackCooldown() <= 0) {
                zombie.setAttackCooldown(config.attackCooldownSec);
                return attackDamage(type, stageLevel, damageMultiplier * zombie.getDamageMultiplier());
            }
        } else {
            zombie.setState(Zombie.State.CHASE);
        }
        return 0;
    }

    /**
     * Sát thương một cú cắn: damage của loại zombie, tăng theo cấp độ, nhân hệ số, tối thiểu 1.
     */
    public int attackDamage(ZombieType type, int stageLevel, double damageMultiplier) {
        double damage = type.getDamage()
                * (1.0 + config.damageBonusPerStage * (stageLevel - 1))
                * damageMultiplier;
        return Math.max(1, (int) Math.round(damage));
    }

    /**
     * Zombie nhận sát thương. Hết máu thì chuyển sang DEAD từ bất kỳ trạng thái nào.
     *
     * @return true nếu cú đánh này làm zombie chết
     */
        public boolean takeDamage(Zombie zombie, int damage) {
        Objects.requireNonNull(zombie, "zombie");
        if (zombie.isDead()) {
            return false;
        }
        zombie.setCurrentHp(zombie.getCurrentHp() - Math.max(0, damage));
        if (zombie.getCurrentHp() <= 0) {
            zombie.setState(Zombie.State.DEAD);
            return true;
        }
        if (zombie.getState() == Zombie.State.IDLE) {
            zombie.setState(Zombie.State.DETECT);
            zombie.setDetectTimer(config.detectDelayMs / 1000.0);
        }
        return false;
    }

}