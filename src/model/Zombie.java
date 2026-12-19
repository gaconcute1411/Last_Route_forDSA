package model;

import java.util.Objects;

/**
 * Một zombie cụ thể trong trận chiến.
 */
public class Zombie {

    public enum State {
        IDLE,
        DETECT,
        CHASE,
        ATTACK,
        DEAD
    }

    private final int id;
    private final ZombieType type;
    /** Máu tối đa của riêng con này (bằng máu tối đa của loại, trừ boss). */
    private final int maxHp;
    /** Boss: máu, sát thương và kích thước vẽ lớn hơn zombie thường cùng loại. */
    private final boolean boss;
    private final double damageMultiplier;
    private final double sizeScale;
    private int currentHp;
    private State state;
    private double distanceToPlayer;
    private double attackCooldown;
    /** Thời gian phản ứng còn lại (giây) khi đang ở trạng thái DETECT. */
    private double detectTimer;

    /**
     * Tạo zombie mới với máu đầy và trạng thái IDLE.
     */
    public Zombie(int id, ZombieType type, double distanceToPlayer) {
        this(id, type, type.getMaxHp(), State.IDLE, distanceToPlayer, 0.0);
    }

    public Zombie(int id, ZombieType type, int currentHp, State state,
                  double distanceToPlayer, double attackCooldown) {
        this(id, type, currentHp, state, distanceToPlayer, attackCooldown,
                false, Objects.requireNonNull(type, "type").getMaxHp(), 1.0, 1.0);
    }

    /**
     * Tạo boss: dựa trên một loại zombie có sẵn, máu = máu loại đó * hpMultiplier,
     * sát thương cắn nhân damageMultiplier, vẽ to gấp sizeScale. Bắt đầu ở trạng thái IDLE, máu đầy.
     */
    public static Zombie createBoss(int id, ZombieType type, double distanceToPlayer,
                                    double hpMultiplier, double damageMultiplier, double sizeScale) {
        int bossHp = Math.max(1, (int) Math.round(
                Objects.requireNonNull(type, "type").getMaxHp() * hpMultiplier));
        return new Zombie(id, type, bossHp, State.IDLE, distanceToPlayer, 0.0,
                true, bossHp, damageMultiplier, sizeScale);
    }

    private Zombie(int id, ZombieType type, int currentHp, State state,
                   double distanceToPlayer, double attackCooldown,
                   boolean boss, int maxHp, double damageMultiplier, double sizeScale) {
        this.id = id;
        this.type = Objects.requireNonNull(type, "type");
        this.boss = boss;
        this.maxHp = Math.max(1, maxHp);
        this.damageMultiplier = damageMultiplier;
        this.sizeScale = sizeScale;
        setCurrentHp(currentHp);
        this.state = Objects.requireNonNull(state, "state");
        setDistanceToPlayer(distanceToPlayer);
        setAttackCooldown(attackCooldown);
        this.detectTimer = 0.0;
    }

    public Zombie copy() {
        Zombie copied = new Zombie(
                this.id,
                this.type,
                this.currentHp,
                this.state,
                this.distanceToPlayer,
                this.attackCooldown,
                this.boss,
                this.maxHp,
                this.damageMultiplier,
                this.sizeScale);
        copied.setDetectTimer(this.detectTimer);
        return copied;
    }

    public int getId() {
        return id;
    }

    public ZombieType getType() {
        return type;
    }

    public int getCurrentHp() {
        return currentHp;
    }

    /** Máu tối đa của con này (khác máu tối đa của loại nếu là boss). */
    public int getMaxHp() {
        return maxHp;
    }

    public boolean isBoss() {
        return boss;
    }

    /** Hệ số sát thương mỗi cú cắn (1.0 với zombie thường). */
    public double getDamageMultiplier() {
        return damageMultiplier;
    }

    /** Hệ số kích thước khi vẽ (1.0 với zombie thường). */
    public double getSizeScale() {
        return sizeScale;
    }

    public void setCurrentHp(int currentHp) {
        this.currentHp = Math.max(0, Math.min(currentHp, maxHp));
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public double getDistanceToPlayer() {
        return distanceToPlayer;
    }

    public void setDistanceToPlayer(double distanceToPlayer) {
        this.distanceToPlayer = Math.max(0.0, distanceToPlayer);
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public void setAttackCooldown(double attackCooldown) {
        this.attackCooldown = Math.max(0.0, attackCooldown);
    }

    public double getDetectTimer() {
        return detectTimer;
    }

    public void setDetectTimer(double detectTimer) {
        this.detectTimer = Math.max(0.0, detectTimer);
    }

    public boolean isDead() {
        return state == State.DEAD || currentHp <= 0;
    }

    @Override
    public String toString() {
        return "Zombie{id=" + id
                + ", type=" + type
                + (boss ? ", BOSS" : "")
                + ", hp=" + currentHp + "/" + maxHp
                + ", state=" + state
                + ", distance=" + distanceToPlayer
                + ", cooldown=" + attackCooldown + "}";
    }
}